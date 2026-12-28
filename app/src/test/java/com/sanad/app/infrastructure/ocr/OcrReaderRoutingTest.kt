package com.sanad.app.infrastructure.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

class OcrReaderRoutingTest {
    @Test fun whitespaceCannotOutrankAReadableAlternateScript() {
        assertEquals(0f,OcrReaderRouting.confidenceForText("  ",.99f))
        assertEquals(.95f,OcrReaderRouting.confidenceForText("متابعة عادية",.95f))
    }
    @Test fun specialistsOverrideScriptPrediction() {
        for (prediction in listOf("latin","arabic")) {
            assertEquals(listOf("date"),OcrReaderRouting.routes("date",prediction,.9f))
            assertEquals(listOf("numeric"),OcrReaderRouting.routes("numeric",prediction,.9f))
        }
    }
    @Test fun confidentClassifierCannotSuppressAnAlternateScript() {
        assertEquals(listOf("latin","arabic"),OcrReaderRouting.routes("auto","arabic",.99f))
        assertEquals(listOf("latin","arabic"),OcrReaderRouting.routes("auto","latin",.99f))
    }
    @Test fun uncertainCropsTryBothReaders() {
        assertEquals(listOf("latin","arabic"),OcrReaderRouting.routes("auto","arabic",.4f))
        assertEquals(listOf("latin","arabic"),OcrReaderRouting.routes("auto","arabic",.9f))
    }
    @Test fun mixedScriptHallucinationLosesToCoherentText() {
        org.junit.Assert.assertTrue(OcrReaderRouting.score("Suivi régulier",.8f,"latin") >
            OcrReaderRouting.score("Suivi كذ",.99f,"arabic"))
        assertEquals(.9f,OcrReaderRouting.score("متابعة عادية",.9f,"arabic"))
        assertEquals(0f,OcrReaderRouting.score("漢字",.99f,"latin"))
    }
    @Test fun classifierBreaksCloseOcrTiesInEitherDirection() {
        org.junit.Assert.assertTrue(OcrReaderRouting.score("متابعة",.8f,"arabic",.95f) >
            OcrReaderRouting.score("Suivi",.85f,"latin",.05f))
        org.junit.Assert.assertTrue(OcrReaderRouting.score("Suivi",.8f,"latin",.95f) >
            OcrReaderRouting.score("متابعة",.85f,"arabic",.05f))
    }
    @Test fun wrongClassifierDoesNotOverrideClearlyBetterOcr() {
        org.junit.Assert.assertTrue(OcrReaderRouting.score("Suivi",.95f,"latin",.01f) >
            OcrReaderRouting.score("متابعة",.4f,"arabic",.99f))
        assertEquals(0f,OcrReaderRouting.score(" ",.99f,"arabic",.99f))
        assertEquals(0f,OcrReaderRouting.score("漢字",.99f,"latin",.99f))
    }
    @Test fun missingOrInvalidClassifierPreservesOcrOnlyDecision() {
        val expected=OcrReaderRouting.score("Suivi",.9f,"latin")
        assertEquals(expected,OcrReaderRouting.score("Suivi",.9f,"latin",null))
        assertEquals(expected,OcrReaderRouting.score("Suivi",.9f,"latin",Float.NaN))
        assertEquals(.9f,OcrReaderRouting.score("24/05",.9f,"date",.01f))
        assertEquals(.9f,OcrReaderRouting.score("270",.9f,"numeric",.99f))
    }
    @Test fun consistentProbeReadingsChooseOneLanguageForTheWholePage() {
        for(script in listOf("latin","arabic")) {
            val other=if(script=="latin")"arabic" else "latin"
            val evidence=List(3) { mapOf(script to .8f,other to .08f) }
            val wrongClassifier=List(3) { mapOf(script to .01f,other to .99f) }
            val decision=OcrReaderRouting.pageLanguage(evidence,wrongClassifier)
            assertEquals(script,decision.script)
            org.junit.Assert.assertTrue(decision.confident)
        }
    }
    @Test fun oneBadProbeDoesNotOverrideTwoClearReadings() {
        val decision=OcrReaderRouting.pageLanguage(listOf(mapOf("arabic" to .9f,"latin" to 0f),
            mapOf("arabic" to .85f,"latin" to 0f),mapOf("arabic" to 0f,"latin" to .25f)),emptyList())
        assertEquals("arabic",decision.script)
        org.junit.Assert.assertTrue(decision.confident)
    }
    @Test fun ambiguousOrMissingTextIsBestEffortWithoutPretendingCertainty() {
        val tied=OcrReaderRouting.pageLanguage(List(3) { mapOf("latin" to .5f,"arabic" to .5f) },emptyList())
        org.junit.Assert.assertFalse(tied.confident)
        val fallback=OcrReaderRouting.pageLanguage(emptyList(),List(3) { mapOf("arabic" to .9f,"latin" to .1f) })
        assertEquals("arabic",fallback.script)
        org.junit.Assert.assertFalse(fallback.confident)
        val empty=OcrReaderRouting.pageLanguage(emptyList(),emptyList())
        assertEquals(.5f,empty.confidence)
        org.junit.Assert.assertFalse(empty.confident)
    }
}
