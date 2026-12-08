package com.irvingguerra.litedash

import java.text.Normalizer
import java.util.Locale

internal enum class VoiceAction {
    LOUDER, QUIETER, MUTE, NEXT, PREVIOUS, PLAY, PAUSE, TOGGLE_PLAY,
    MUSIC, RADIO, MAP, SETTINGS, APPS, HOME, NAVIGATE, HOME_ADDRESS, WORK_ADDRESS, CANCEL,
}

internal data class VoiceCommand(val action: VoiceAction, val destination: String? = null)

private val voiceAliases = mapOf(
    VoiceAction.LOUDER to "aumentar volume|aumentar o volume|aumente o volume|subir volume|subir o volume|mais alto|volume up|sube el volumen",
    VoiceAction.QUIETER to "diminuir volume|diminuir o volume|diminua o volume|baixar volume|abaixar o volume|mais baixo|volume down|baja el volumen",
    VoiceAction.MUTE to "silenciar|mudo|alternar mudo|mute|silencio",
    VoiceAction.NEXT to "trocar faixa|trocar de faixa|passar musica|proxima musica|proxima faixa|avancar faixa|pular musica|next track|siguiente cancion",
    VoiceAction.PREVIOUS to "faixa anterior|musica anterior|voltar faixa|voltar musica|previous track|cancion anterior",
    VoiceAction.PLAY to "tocar musica|retomar musica|continuar musica|reproduzir|play|reproducir",
    VoiceAction.PAUSE to "pausar|pausar musica|parar musica|pause|pausar musica",
    VoiceAction.TOGGLE_PLAY to "tocar ou pausar|play pause",
    VoiceAction.MUSIC to "abrir musica|abrir player|open music|abre musica",
    VoiceAction.RADIO to "abrir radio|open radio|abre la radio",
    VoiceAction.MAP to "abrir mapa|mostrar mapa|open map|abre el mapa",
    VoiceAction.SETTINGS to "abrir configuracoes|abrir ajustes|open settings|abre ajustes",
    VoiceAction.APPS to "abrir aplicativos|mostrar aplicativos|open apps|abre aplicaciones",
    VoiceAction.HOME to "voltar para o inicio|tela inicial|ir para o inicio|show dashboard|pantalla de inicio",
    VoiceAction.NAVIGATE to "abrir navegacao|navegar|iniciar navegacao|abrir o navegador|tracar rota|start navigation|open navigation|abrir navegacion|iniciar navegacion",
    VoiceAction.HOME_ADDRESS to "ir para casa|navegar para casa|me leve para casa|drive home|ir a casa",
    VoiceAction.WORK_ADDRESS to "ir para o trabalho|navegar para o trabalho|ir para trabalho|drive to work|ir al trabajo",
    VoiceAction.CANCEL to "cancelar|cancela|cancel",
).flatMap { (action, phrases) -> phrases.split('|').map { it to action } }.toMap()

private val destinationPrefixes = listOf(
    "iniciar navegacao para", "abrir navegacao para", "tracar rota para", "navegar para",
    "me leve para", "como chegar em", "ir para", "navigate to", "take me to", "navegar a", "llevarme a",
)
private val voiceWordSplit = Regex("\\s+")
private val voiceMarks = Regex("\\p{M}+")

private fun voiceKey(text: String): String =
    Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(voiceMarks, "").trim(' ', '.', ',', '?', '!', ':', ';')

internal fun parseVoiceCommand(text: String, askingDestination: Boolean = false): VoiceCommand? {
    val words = text.trim().take(300).split(voiceWordSplit)
    val normalized = words.joinToString(" ") { voiceKey(it) }.trim()
    if (normalized.isEmpty()) return null
    val action = voiceAliases[normalized]
    if (action in listOf(VoiceAction.CANCEL, VoiceAction.HOME_ADDRESS, VoiceAction.WORK_ADDRESS)) {
        return VoiceCommand(checkNotNull(action))
    }
    if (askingDestination) {
        val address = when (normalized) {
            "casa", "home" -> return VoiceCommand(VoiceAction.HOME_ADDRESS)
            "trabalho", "o trabalho", "work" -> return VoiceCommand(VoiceAction.WORK_ADDRESS)
            else -> text.trim().take(300)
        }
        return VoiceCommand(VoiceAction.NAVIGATE, address)
    }
    if (action != null) return VoiceCommand(action)
    val prefix = destinationPrefixes.firstOrNull { normalized.startsWith("$it ") } ?: return null
    val address = words.drop(prefix.count { it == ' ' } + 1).joinToString(" ").trim()
    return address.takeIf(String::isNotEmpty)?.let { VoiceCommand(VoiceAction.NAVIGATE, it) }
}
