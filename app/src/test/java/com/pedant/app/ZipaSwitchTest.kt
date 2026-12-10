package com.pedant.app

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** A phone with the earlier ZIPA model has it deleted, so setup downloads the current one; the current one is kept. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ZipaSwitchTest {

    private val app = RuntimeEnvironment.getApplication()
    private val zipa = File(app.getExternalFilesDir(null) ?: app.filesDir, "models/zipa")

    private fun install(repo: String?) {
        zipa.deleteRecursively()
        zipa.mkdirs()
        File(zipa, "model.int8.onnx").writeText("model")
        File(zipa, "tokens.txt").writeText("tokens")
        File(zipa, ".complete").createNewFile()
        repo?.let { File(zipa, ".repo").writeText(it) }
    }

    @Test
    fun theEarlierModelIsDeleted() {
        install(null)
        ModelStore(app).dropOldZipa()
        assertFalse(File(zipa, "model.int8.onnx").exists())
    }

    @Test
    fun anotherRepositorysModelIsDeleted() {
        install("anyspeech/zipa-large-crctc-500k")
        ModelStore(app).dropOldZipa()
        assertFalse(File(zipa, "model.int8.onnx").exists())
    }

    @Test
    fun theCurrentModelIsKept() {
        install(ModelStore.ZIPA_REPO)
        ModelStore(app).dropOldZipa()
        assertTrue(File(zipa, "model.int8.onnx").exists())
    }

    @Test
    fun aDownloadUnderWayIsLeftAlone() {
        install(null)
        File(zipa, ".complete").delete()
        ModelStore(app).dropOldZipa()
        assertTrue(File(zipa, "model.int8.onnx").exists())
    }
}
