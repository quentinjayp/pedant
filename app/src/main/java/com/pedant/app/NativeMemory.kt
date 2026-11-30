package com.pedant.app

/**
 * The memory the models' native code has freed, given back to the phone. Freed memory stays with
 * the app's memory allocator, for reuse, until the allocator gets round to returning it: after
 * the speech recognizer was given back, its 358 MB took 5–10 s to reach the phone, while Gemma
 * was already translating. Called whenever a model or a Gemma conversation is given back.
 */
object NativeMemory {
    private val loaded = runCatching { System.loadLibrary("pedant_espeak") }.isSuccess

    private external fun nativeGiveBack(): Boolean

    /** Gives freed memory back now; false if it couldn't (no native library, as in tests). */
    fun giveBack(): Boolean =
        loaded && runCatching { Profile.section("Give freed memory back") { nativeGiveBack() } }.getOrDefault(false)
}
