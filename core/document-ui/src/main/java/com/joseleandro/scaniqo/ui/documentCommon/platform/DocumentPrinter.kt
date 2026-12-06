package com.joseleandro.scaniqo.ui.documentCommon.platform

import android.print.PrintManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.joseleandro.scaniqo.core.documentui.R
import com.joseleandro.scaniqo.domain.model.DocumentModel
import com.joseleandro.scaniqo.domain.model.PdfPasswordRequiredException
import com.joseleandro.scaniqo.domain.model.ReadableDocument
import com.joseleandro.scaniqo.domain.repository.DocumentReaderRepository
import com.joseleandro.scaniqo.ui.components.findActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/** A impressão possui sua própria cópia temporária, separada da sessão do leitor. */
@Composable
internal fun rememberDocumentPrinter(
    repository: DocumentReaderRepository = koinInject(),
    onFailure: () -> Unit,
): (DocumentModel, String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val failure by rememberUpdatedState(onFailure)
    var pending by remember { mutableStateOf<Pair<DocumentModel, String>?>(null) }
    var preparing by remember { mutableStateOf(false) }
    var incorrectPassword by remember { mutableStateOf(false) }

    fun print(document: DocumentModel, name: String, password: String? = null) {
        if (preparing) return
        preparing = true
        incorrectPassword = false
        scope.launch {
            var readable: ReadableDocument? = null
            try {
                readable = repository.open(document, password)
                currentCoroutineContext().ensureActive()
                val activity = requireNotNull(context.findActivity())
                val manager = requireNotNull(activity.getSystemService(PrintManager::class.java))
                val adapter = DocumentPrintAdapter(activity, readable, name, repository)
                // A partir daqui o adapter possui a sessão, inclusive se print() falhar.
                readable = null
                try {
                    manager.print(name, adapter, null)
                } catch (exception: Exception) {
                    adapter.dispose()
                    throw exception
                }
                pending = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: PdfPasswordRequiredException) {
                pending = document to name
                incorrectPassword = password != null
            } catch (_: Exception) {
                pending = null
                failure()
            } finally {
                readable?.let { withContext(NonCancellable) { repository.close(it) } }
                preparing = false
            }
        }
    }

    pending?.let { (document, name) ->
        PrintPasswordDialog(
            busy = preparing,
            incorrect = incorrectPassword,
            onConfirm = { print(document, name, it) },
            onDismiss = { if (!preparing) pending = null },
        )
    }

    return { document, name -> if (pending == null) print(document, name) }
}

@Composable
private fun PrintPasswordDialog(
    busy: Boolean,
    incorrect: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var password by remember { mutableStateOf("") }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) password = ""
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        modifier = modifier,
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
        title = { Text(stringResource(R.string.document_print_password_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.document_print_password_body))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.document_print_password_label)) },
                    singleLine = true,
                    enabled = !busy,
                    isError = incorrect,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    supportingText = if (incorrect) {
                        { Text(stringResource(R.string.document_print_password_incorrect)) }
                    } else null,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val submitted = password
                    password = ""
                    onConfirm(submitted)
                },
                enabled = !busy && password.isNotEmpty(),
            ) { Text(stringResource(R.string.document_print_password_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(stringResource(R.string.document_print_password_cancel))
            }
        },
    )
}

@Preview(name = "Senha para impressão", locale = "pt-rBR")
@Composable
private fun PrintPasswordDialogPreview() {
    ScaniqoTheme {
        PrintPasswordDialog(busy = false, incorrect = false, onConfirm = {}, onDismiss = {})
    }
}
