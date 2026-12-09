package com.pedant.app

import org.junit.Assert.assertTrue
import org.junit.Test

/** A word said on its own, as in word by word. */
class WordAloneTest {

    /** "Au" (/o/) has one sound: one extra sound heard with it is forgiven, as for words of 2 or 3 sounds. */
    @Test
    fun aOneSoundWordForgivesOneExtraSound() {
        val result = Matching.checkWordAlone(RefWord("Au", listOf("o")), transcript = "", heardSounds = listOf("o", "ʊ"))
        assertTrue("o ʊ for /o/ scored ${result.score}", result.passed)
    }
}
