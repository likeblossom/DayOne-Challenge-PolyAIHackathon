package com.sanad.app.infrastructure.ocr

import java.io.File
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ActiveModelAssetsTest {
    private val assets = listOf(File("src/main/assets"),File("app/src/main/assets")).first { it.isDirectory }

    @Test fun formBundlesUseTheSharedTextReadersAndRetainNumericFallbacks() {
        val forms=File(assets,"forms").listFiles()!!.filter { File(it,"spec.json").isFile }
        assertEquals(8,forms.size)
        for(form in forms) {
            val pipeline=JSONObject(File(form,"spec.json").readText()).getJSONObject("pipeline")
            val text=pipeline.getJSONObject("handwriting_recognition")
            assertEquals(FormOcrConfig.FAST_LATIN_DIRECTORY,text.getString("model_directory"))
            assertEquals(FormOcrConfig.HANDWRITING_ARABIC_DIRECTORY,text.getString("arabic_model_directory"))
            assertEquals("models/dayone/script.onnx",text.getString("script_model"))
            for(route in listOf("numeric","date")) {
                val reader=pipeline.getJSONObject("${route}_recognition")
                assertEquals(FormOcrConfig.FAST_NUMERIC_DIRECTORY,reader.getString("model_directory"))
                assertEquals("models/dayone/$route",reader.getString("fallback_model_directory"))
                assertTrue(File(assets,reader.getString("fallback_model_directory")+"/reader.json").isFile)
            }
        }
    }

    @Test fun scriptClassifierMetadataDeclaresBothLanguages() {
        val config=JSONObject(File(assets,"models/dayone/script.json").readText())
        assertEquals(160,config.getInt("size"))
        val classes=config.getJSONArray("classes")
        assertEquals(setOf("arabic","latin"),(0 until classes.length()).map(classes::getString).toSet())
    }

    @Test fun specialistManifestContainsOnlyActiveFallbackReaders() {
        val files=JSONObject(File(assets,"models/dayone/weights_manifest.json").readText()).getJSONObject("files")
        val keys=files.keys().asSequence().toList()
        assertEquals(4,keys.size)
        assertEquals(setOf("numeric","date"),keys.map { it.substringBefore('/') }.toSet())
    }
}
