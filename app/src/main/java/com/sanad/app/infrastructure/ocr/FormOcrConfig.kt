package com.sanad.app.infrastructure.ocr

internal object FormOcrConfig {
    enum class Engine { DAYONE, PP_OCR }
    enum class Profile { FAST_CTC }
    data class Reader(val engine: Engine, val directory: String)

    val FORM_1 = Profile.FAST_CTC
    val FORM_2 = Profile.FAST_CTC
    val FORM_3 = Profile.FAST_CTC
    val FORM_4 = Profile.FAST_CTC
    val FORM_5 = Profile.FAST_CTC
    val FORM_6 = Profile.FAST_CTC
    val FORM_7 = Profile.FAST_CTC
    val FORM_8 = Profile.FAST_CTC
    const val FAST_LATIN_DIRECTORY = "models/ppocrv5_latin"
    const val FAST_NUMERIC_DIRECTORY = "models/ppocrv5_numeric"
    const val HANDWRITING_ARABIC_DIRECTORY = "models/ppocrv5_arabic_handwriting"
    const val NUMERIC_ARABIC_DIRECTORY = "models/ppocrv5_arabic_numeric"
    enum class ArabicModel(val directory: String) {
        HANDWRITING(HANDWRITING_ARABIC_DIRECTORY),
        NUMERIC(NUMERIC_ARABIC_DIRECTORY),
    }
    val ARABIC_TEXT_READER = ArabicModel.HANDWRITING
    val ARABIC_NUMERIC_READER = ArabicModel.NUMERIC

    val ARABIC_FAST_NUMERIC_FORMS = setOf(
        "MotherHistory", "Pregnancy", "Delivery",
        "MotherEarlyPP", "NeonateEarlyPN",
        "MotherLatePP", "NeonateLatePN",
    )
    const val INVALID_NUMERIC_SPECIALIST_FALLBACK = true
    const val FAST_LATIN_NUMERICS = true

    const val LATIN_NUMERIC_HORIZONTAL_SCALE = 1.5

    const val LATIN_HANDWRITING_SECOND_PASS = true
    const val LATIN_HANDWRITING_DIRECTORY = "models/pylaia_french_handwriting"
    const val MAX_LATIN_HANDWRITING_CROPS = 12
    const val LATIN_HANDWRITING_BUDGET_MS = 3000L
    private val quantityTokens=Regex("\\p{Nd}+")
    private fun coherentLatin(text:String):Boolean = text.any(Char::isLetter) && text.filter(Char::isLetter).all {
        Character.UnicodeScript.of(it.code)==Character.UnicodeScript.LATIN
    } && '\uFFFD' !in text
    fun attemptLatinHandwriting(original:PpOcrResult):Boolean = original.confidence<.85f && original.text.length>=2 && coherentLatin(original.text)
    fun useLatinHandwriting(original:PpOcrResult,candidate:PpOcrResult):Boolean = candidate.text!=original.text && attemptLatinHandwriting(original) &&
        candidate.confidence>=.95f && candidate.confidence>=original.confidence+.1f && coherentLatin(candidate.text) &&
        candidate.text.count(Char::isLetter)>=2 && candidate.text.length>=original.text.length*.6 && candidate.text.length<=original.text.length*1.6 &&
        quantityTokens.findAll(original.text).map { it.value }.toList()==quantityTokens.findAll(candidate.text).map { it.value }.toList()
    const val MAX_SPECIALIST_RETRIES = 2
    const val SPECIALIST_RETRY_BUDGET_MS = 8000L

    fun needsDateConfirmation(result:PpOcrResult):Boolean {
        val raw=result.unconstrainedText ?: return false
        if(raw.isBlank() || raw==result.text)return false
        return raw.count(Char::isDigit)!=result.text.count(Char::isDigit)
    }

    fun needsSpecialist(issues: List<String>): Boolean = issues.any {
        it !in setOf("INFERRED_UNIT_REQUIRES_REVIEW", "OUTSIDE_OCR_SANITY_RANGE", "OUTSIDE_TRANSCRIPTION_REVIEW_RANGE", "INCOMPLETE_DATE_REQUIRES_REVIEW", "AMBIGUOUS_CENTURY_REQUIRES_REVIEW")
    }

    fun isArabicDirectory(directory: String): Boolean = ArabicModel.entries.any { it.directory == directory }

    fun arabicModel(form: String): ArabicModel {
        profile(form)
        return ARABIC_TEXT_READER
    }

    fun profile(form: String): Profile = when (form) {
        "RecordDetails" -> FORM_1
        "MotherHistory" -> FORM_2
        "Pregnancy" -> FORM_3
        "Delivery" -> FORM_4
        "MotherEarlyPP" -> FORM_5
        "NeonateEarlyPN" -> FORM_6
        "MotherLatePP" -> FORM_7
        "NeonateLatePN" -> FORM_8
        else -> error("Unknown OCR form: $form")
    }

    fun reader(form: String, route: String, specialistDirectory: String, numericalScript: String = "latin"): Reader {
        require(route in setOf("latin", "arabic", "numeric", "date"))
        profile(form)
        return when {
            route == "arabic" -> Reader(Engine.PP_OCR, ARABIC_TEXT_READER.directory)
            route in setOf("numeric", "date") && numericalScript == "arabic" ->
                if (form in ARABIC_FAST_NUMERIC_FORMS) Reader(Engine.PP_OCR, ARABIC_NUMERIC_READER.directory)
                else Reader(Engine.DAYONE, specialistDirectory)
            route in setOf("numeric", "date") && FAST_LATIN_NUMERICS ->
                Reader(Engine.PP_OCR, FAST_NUMERIC_DIRECTORY)
            else -> Reader(Engine.PP_OCR, FAST_LATIN_DIRECTORY)
        }
    }
}
