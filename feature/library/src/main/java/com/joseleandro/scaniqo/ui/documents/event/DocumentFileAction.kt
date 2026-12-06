package com.joseleandro.scaniqo.ui.documents.event

/** Opções do arquivo, independentes das rotas usadas pelo aplicativo. */
enum class DocumentFileAction {
    COPY_TO_DRIVE,
    SHARE,
    EXPORT_PDF,
    MERGE,
    SET_PASSWORD,
    COMPRESS_PDF,
    FILL_AND_SIGN,
    SAVE_AS_JPEG,
    EDIT_SCAN,
    RENAME,
    PRINT,
    VIEW,
    DELETE,
}
