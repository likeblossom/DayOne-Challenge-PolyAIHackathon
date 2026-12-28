package com.sanad.app.infrastructure.ocr

internal object OcrReaderRouting {
    const val INITIAL_SCRIPT_PROBES = 3
    const val MAX_SCRIPT_PROBES = 5
    data class LanguageDecision(val script:String,val confidence:Float,val confident:Boolean)

    fun pageLanguage(scores:List<Map<String,Float>>, classifier:List<Map<String,Float>>):LanguageDecision {
        val readable=scores.filter { row->row.values.any { it.isFinite() && it>0f } }
        val evidence=readable.ifEmpty { classifier }
        fun total(script:String)=evidence.sumOf { (it[script] ?: 0f).takeIf(Float::isFinite)?.coerceAtLeast(0f)?.toDouble() ?: 0.0 }
        val latin=total("latin");val arabic=total("arabic")
        val script=if(arabic>latin)"arabic" else "latin"
        val confidence=if(latin+arabic>0) ((if(script=="latin")latin else arabic)/(latin+arabic)).toFloat() else .5f
        val votes=readable.count { (it[script] ?: 0f) > (it[if(script=="latin")"arabic" else "latin"] ?: 0f) }
        return LanguageDecision(script,confidence,readable.size>=2 && votes>=2 && confidence>=.8f)
    }

    fun confidenceForText(text: String, confidence: Float): Float = if (text.isBlank()) 0f else confidence
    fun routes(fieldRoute: String, predictedScript: String, confidence: Float): List<String> = when {
        fieldRoute in setOf("date","numeric","latin","arabic") -> listOf(fieldRoute)

        else -> listOf("latin","arabic")
    }

    fun score(text: String, confidence: Float, route: String, scriptProbability: Float? = null): Float {
        val letters = text.filter(Char::isLetter)
        if (text.isBlank()) return 0f
        if (route !in setOf("latin", "arabic") || letters.isEmpty()) return confidence
        fun arabic(c: Char) = c.code in 0x0600..0x06ff || c.code in 0x0750..0x077f ||
            c.code in 0x08a0..0x08ff || c.code in 0xfb50..0xfdff || c.code in 0xfe70..0xfeff
        val matching = letters.count { if (route == "arabic") arabic(it)
            else Character.UnicodeScript.of(it.code) == Character.UnicodeScript.LATIN }
        val purity = matching.toFloat() / letters.length

        val ocrScore = confidence * purity * purity

        val prior = scriptProbability?.takeIf { it.isFinite() }?.coerceIn(0f,1f) ?: return ocrScore
        return ocrScore * (.75f + .25f * prior)
    }
}
