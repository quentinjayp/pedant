package com.pedant.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** A topic's lesson chat: saved and loaded as it was. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LessonChatTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun aChatIsLoadedAsItWasSaved() {
        val chat = LessonChat(
            listOf(
                LessonLine.Start("Hello"),
                LessonLine.Tutor("Greetings for any time of day."),
                LessonLine.Tutor("Now say “Bon”.", play = "Bon"),
                LessonLine.Tip("Formal: to someone you don't know, or to be polite."),
                LessonLine.Yours("Which country are you from?", LessonLine.Yours.how("English", "French")),
                LessonLine.Phrase(listOf("Enchanté.", "Enchantée."), listOf("ɑ̃ʃɑ̃te", null), Register.Formal),
                LessonLine.Said("bonjour"),
                LessonLine.Tried(ChatItem.Attempt("bonjour", "bɔ̃ʒuʁ", QuizSamples.result("Bonjour.", wrong = setOf(0)), "Bonjour.")),
                LessonLine.Learned(listOf(listOf("Bonjour.") to "Hello. / Good morning.")),
            ),
            lessonId = "hello",
            position = 3,
            stepStart = 5,
        )
        val file = LessonChat.file(folder.root, "fr", "greetings")
        chat.save(file)
        assertEquals(chat, LessonChat.load(file))
    }

    @Test
    fun aLineOfAnUnknownTypeIsLeftOut() {
        val file = LessonChat.file(folder.root, "fr", "greetings")
        file.writeText(
            """{"lines":[{"type":"tutor","text":"Hello."},{"type":"later"},{"type":"tip","text":"A tip."}],""" +
                """"lessonId":"hello","position":1,"stepStart":0}""",
        )
        assertEquals(listOf(LessonLine.Tutor("Hello."), LessonLine.Tip("A tip.")), LessonChat.load(file)?.lines)
    }

    @Test
    fun noChatYet() {
        assertNull(LessonChat.load(File(folder.root, "none.json")))
    }
}
