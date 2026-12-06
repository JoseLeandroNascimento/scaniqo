package com.joseleandro.scaniqo.ui.documentCommon.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.pdf.PrintedPdfDocument
import android.util.Log
import androidx.core.net.toUri
import com.joseleandro.scaniqo.domain.model.ReadableDocument
import com.joseleandro.scaniqo.domain.repository.DocumentReaderRepository
import java.io.FilterOutputStream
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Owns the readable PDF until the print framework finishes, including time spent outside the app.
 * The caller must call [dispose] if PrintManager.print fails before the framework takes ownership.
 */
class DocumentPrintAdapter(
    context: Context,
    private val document: ReadableDocument,
    private val documentName: String,
    private val repository: DocumentReaderRepository,
) : PrintDocumentAdapter() {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val lifetime = SupervisorJob()
    private val scope = CoroutineScope(lifetime + Dispatchers.Main.immediate)
    private var attributes: PrintAttributes? = null
    private var writeJob: Job? = null
    private var disposed = false

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (disposed || cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
            return
        }
        attributes = newAttributes
        if (document.pageCount < 1) {
            callback.onLayoutFailed(null)
            return
        }
        callback.onLayoutFinished(
            PrintDocumentInfo.Builder(documentName)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(document.pageCount)
                .build(),
            oldAttributes != newAttributes,
        )
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback,
    ) {
        val printAttributes = attributes
        if (disposed || cancellationSignal.isCanceled) {
            destination.close()
            callback.onWriteCancelled()
            return
        }
        if (printAttributes == null) {
            destination.close()
            callback.onWriteFailed(null)
            return
        }
        val previous = writeJob
        previous?.cancel()
        val delivered = AtomicBoolean(false)
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                previous?.join()
                val written = withContext(Dispatchers.IO) {
                    writePages(pages, destination, printAttributes, cancellationSignal)
                }
                if (delivered.compareAndSet(false, true)) callback.onWriteFinished(written)
            } catch (cancelled: CancellationException) {
                runCatching { destination.close() }
                if (delivered.compareAndSet(false, true)) callback.onWriteCancelled()
                throw cancelled
            } catch (_: Exception) {
                runCatching { destination.close() }
                if (delivered.compareAndSet(false, true)) callback.onWriteFailed(null)
            } catch (_: OutOfMemoryError) {
                runCatching { destination.close() }
                if (delivered.compareAndSet(false, true)) callback.onWriteFailed(null)
            }
        }
        writeJob = job
        job.invokeOnCompletion { cause ->
            // A job cancelled before it starts still owes the framework a result and a closed fd.
            runCatching { destination.close() }
            mainHandler.post {
                cancellationSignal.setOnCancelListener(null)
                if (cause is CancellationException && delivered.compareAndSet(false, true)) {
                    callback.onWriteCancelled()
                }
            }
        }
        cancellationSignal.setOnCancelListener { job.cancel() }
        job.start()
    }

    override fun onFinish() {
        dispose()
    }

    fun dispose() {
        if (disposed) return
        disposed = true
        lifetime.cancel()
        // Cleanup outlives the UI and waits until rendering releases the source descriptor.
        CoroutineScope(Dispatchers.IO).launch {
            lifetime.cancelAndJoin()
            try {
                repository.close(document)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                Log.w("DocumentPrintAdapter", "Could not remove the print workspace")
            }
        }
    }

    private suspend fun writePages(
        requestedPages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        printAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
    ): Array<PageRange> {
        val context = currentCoroutineContext()
        fun checkCancelled() {
            context.ensureActive()
            if (cancellationSignal.isCanceled) throw CancellationException("Print cancelled")
        }
        checkCancelled()
        val descriptor = appContext.contentResolver.openFileDescriptor(document.pdfUri.toUri(), "r")
            ?: throw IOException("PDF is unavailable")
        val renderer = try {
            PdfRenderer(descriptor)
        } catch (failure: Throwable) {
            descriptor.close()
            throw failure
        }
        renderer.use { source ->
            val selected = (0 until source.pageCount).filter { page ->
                requestedPages.any { page in it.start..it.end }
            }
            require(selected.isNotEmpty())
            val output = PrintedPdfDocument(appContext, printAttributes)
            try {
                val content = output.pageContentRect
                require(content.width() > 0 && content.height() > 0)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                val resolution = printAttributes.resolution
                val dpi = min(
                    resolution?.horizontalDpi ?: DEFAULT_DPI,
                    resolution?.verticalDpi ?: DEFAULT_DPI,
                ).coerceIn(72, DEFAULT_DPI)
                selected.forEach { pageNumber ->
                    checkCancelled()
                    source.openPage(pageNumber).use { page ->
                        val scale = min(
                            content.width().toFloat() / page.width,
                            content.height().toFloat() / page.height,
                        )
                        val width = page.width * scale
                        val height = page.height * scale
                        val rasterScale = min(
                            dpi / POINTS_PER_INCH,
                            MAX_BITMAP_SIDE / maxOf(width, height),
                        )
                        val bitmap = Bitmap.createBitmap(
                            (width * rasterScale).roundToInt().coerceAtLeast(1),
                            (height * rasterScale).roundToInt().coerceAtLeast(1),
                            Bitmap.Config.ARGB_8888,
                        )
                        try {
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            checkCancelled()
                            val printedPage = output.startPage(pageNumber)
                            try {
                                val left = content.left + (content.width() - width) / 2f
                                val top = content.top + (content.height() - height) / 2f
                                printedPage.canvas.drawBitmap(
                                    bitmap, null, RectF(left, top, left + width, top + height), paint,
                                )
                            } finally {
                                output.finishPage(printedPage)
                            }
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
                checkCancelled()
                ParcelFileDescriptor.AutoCloseOutputStream(destination).use { stream ->
                    val cancellable = object : FilterOutputStream(stream) {
                        override fun write(value: Int) {
                            checkCancelled()
                            out.write(value)
                        }

                        override fun write(buffer: ByteArray, offset: Int, length: Int) {
                            checkCancelled()
                            out.write(buffer, offset, length)
                        }
                    }
                    output.writeTo(cancellable)
                    cancellable.flush()
                }
                checkCancelled()
            } finally {
                output.close()
            }
            return selected.map { PageRange(it, it) }.toTypedArray()
        }
    }

    private companion object {
        const val DEFAULT_DPI = 300
        const val MAX_BITMAP_SIDE = 3500f
        const val POINTS_PER_INCH = 72f
    }
}
