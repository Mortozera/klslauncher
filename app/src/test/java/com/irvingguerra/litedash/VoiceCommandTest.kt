package com.irvingguerra.litedash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceCommandTest {
    @Test
    fun understandsPortugueseMediaAndVolumeCommands() {
        assertEquals(VoiceAction.LOUDER, parseVoiceCommand("Aumentar o volume!")?.action)
        assertEquals(VoiceAction.QUIETER, parseVoiceCommand("Diminuir volume")?.action)
        assertEquals(VoiceAction.NEXT, parseVoiceCommand("Próxima   faixa.")?.action)
        assertEquals(VoiceAction.PREVIOUS, parseVoiceCommand("Faixa anterior")?.action)
        assertEquals(VoiceAction.PAUSE, parseVoiceCommand("Pausar música")?.action)
    }

    @Test
    fun acceptsDirectAndTwoTurnDestinations() {
        val address = "Rua São João, 123"
        val navigation = VoiceCommand(VoiceAction.NAVIGATE, address)
        assertEquals(VoiceCommand(VoiceAction.NAVIGATE), parseVoiceCommand("Abrir navegação"))
        assertEquals(navigation, parseVoiceCommand("Navegar para $address"))
        assertEquals(navigation, parseVoiceCommand(address, askingDestination = true))
        assertEquals(VoiceAction.HOME_ADDRESS, parseVoiceCommand("Casa", askingDestination = true)?.action)
        assertEquals(VoiceAction.CANCEL, parseVoiceCommand("Cancelar", askingDestination = true)?.action)
        assertNull(parseVoiceCommand(address))
        assertNull(parseVoiceCommand("  ", askingDestination = true))
    }
}
