package com.joseleandro.scaniqo.core.navigation

import androidx.navigation3.runtime.NavKey
import com.joseleandro.scaniqo.domain.model.PdfImageFormat
import com.joseleandro.scaniqo.ui.documentEditor.model.DocumentTool
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Origem explícita para distinguir ferramentas avulsas do editor de PDF. */
@Serializable
enum class DocumentToolOrigin { SIGNATURE, FILL_PAGE }

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    @SerialName("documents")
    data object Documents : AppRoute

    @Serializable
    @SerialName("trash")
    data object Trash : AppRoute

    @Serializable
    @SerialName("tools")
    data object Tools : AppRoute

    @Serializable
    @SerialName("extract_pages")
    data class ExtractPages(val documentId: Long? = null) : AppRoute

    @Serializable
    @SerialName("pdf_to_images")
    data class PdfToImages(
        val documentId: Long? = null,
        val imageFormat: PdfImageFormat? = null,
    ) : AppRoute

    @Serializable
    @SerialName("compress_pdf")
    data class CompressPdf(val documentId: Long? = null) : AppRoute

    @Serializable
    @SerialName("document_search")
    data object DocumentSearch : AppRoute

    @Serializable
    @SerialName("document_reader")
    data class DocumentReader(
        val documentId: Long,
        val initialPageNumber: Int? = null,
    ) : AppRoute

    @Serializable
    @SerialName("document_viewer")
    data class DocumentViewer(
        val documentId: Long,
        /** Página inicial solicitada pela busca, começando em 1. */
        val initialPageNumber: Int? = null,
        /** Ausente em documentos abertos no editor, inclusive ferramentas internas. */
        val toolOrigin: DocumentToolOrigin? = null,
    ) : AppRoute

    @Serializable
    @SerialName("document_signature")
    data class DocumentSignature(val documentId: Long) : AppRoute

    @Serializable
    @SerialName("document_merge")
    data class DocumentMerge(val documentId: Long? = null) : AppRoute

    @Serializable
    @SerialName("document_editor_tool")
    data class DocumentEditorTool(val documentId: Long, val tool: DocumentTool) : AppRoute

    @Serializable
    @SerialName("tags")
    data object Tags : AppRoute

    @Serializable
    @SerialName("tag_editor")
    data class TagEditor(val tagId: Long? = null) : AppRoute

    @Serializable
    @SerialName("signatures")
    data object Signatures : AppRoute

    @Serializable
    @SerialName("settings")
    data object Settings : AppRoute

    @Serializable
    @SerialName("premium")
    data object Premium : AppRoute

    @Serializable
    @SerialName("language_settings")
    data object LanguageSettings : AppRoute

    @Serializable
    @SerialName("personalization")
    data object Personalization : AppRoute

    @Serializable
    @SerialName("pdf_preferences")
    data object PdfPreferences : AppRoute

    @Serializable
    @SerialName("password_settings")
    data object PasswordSettings : AppRoute

    @Serializable
    @SerialName("drive_backup")
    data object DriveBackup : AppRoute
}
