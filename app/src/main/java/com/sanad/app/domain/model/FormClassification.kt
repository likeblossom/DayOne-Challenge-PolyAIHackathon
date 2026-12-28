package com.sanad.app.domain.model

data class FormClassification(val formType: String, val confidence: Float = 1f, val needsReview: Boolean = false)
