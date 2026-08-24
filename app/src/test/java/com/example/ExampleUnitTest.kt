package com.example

import com.example.ai.MaxAiService
import com.example.data.model.ActionType
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    private val aiService = MaxAiService()

    @Test
    fun testMaxAddressesUserAsBoss() {
        val res = aiService.parseCommandLocally("Kaise ho bhai?", "Boss")
        assertTrue(res.replyText.contains("Boss"))
    }

    @Test
    fun testTorchCommand() {
        val res = aiService.parseCommandLocally("Torch on karo", "Boss")
        assertTrue(res.actions.any { it.type == ActionType.TOGGLE_TORCH && it.torchState == true })
        assertTrue(res.replyText.contains("Boss"))
    }

    @Test
    fun testHotspotCommand() {
        val res = aiService.parseCommandLocally("Hotspot on karo", "Boss")
        assertTrue(res.actions.any { it.type == ActionType.OPEN_HOTSPOT })
        assertTrue(res.replyText.contains("Boss"))
    }

    @Test
    fun testVolumeCommand() {
        val res = aiService.parseCommandLocally("Volume full karo", "Boss")
        assertTrue(res.actions.any { it.type == ActionType.SET_VOLUME && it.volumeLevel == 100 })
    }

    @Test
    fun testWhatsAppCommand() {
        val res = aiService.parseCommandLocally("WhatsApp kholo", "Boss")
        assertTrue(res.actions.any { it.type == ActionType.OPEN_APP })
    }

    @Test
    fun testCallCommand() {
        val res = aiService.parseCommandLocally("9876543210 par call lagao", "Boss")
        assertTrue(res.actions.any { it.type == ActionType.MAKE_CALL })
    }

    @Test
    fun testSmartReplyGeneration() {
        val replies = aiService.generateQuickReplies("Kahan ho bhai?")
        assertTrue(replies.isNotEmpty())
    }

    @Test
    fun testWakeWordPrefixStripping() {
        val input = "Hey Max torch on karo"
        val cleanCommand = input
            .replace(Regex("(?i)^(hey\\s*max|hello\\s*max|hi\\s*max|suno\\s*max|sun\\s*max|ok\\s*max|max\\s*bhai|boss\\s*max|max)"), "")
            .replace(",", "")
            .trim()
        assertEquals("torch on karo", cleanCommand)

        val res = aiService.parseCommandLocally(cleanCommand, "Boss")
        assertTrue(res.actions.any { it.type == ActionType.TOGGLE_TORCH })
    }
}
