package com.sanad.app.domain.form

data class FormAssetBundle(
    val formId: String,
    val titleStringResource: String,
    val templatePath: String,
    val anchorsPath: String,
    val anchorModelPath: String,
    val handwritingRecognitionDirectory: String,
    val numericRecognitionDirectory: String,
)
