package ru.mirea.dev.hub.service

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.util.Base64

internal object RepositoryPreview {
    const val MAX_BYTES = 512 * 1024

    fun validPath(path: String, allowRoot: Boolean): Boolean {
        if (path.isEmpty()) return allowRoot
        return path.length <= 4096 && path.split('/').all { segment ->
            segment.isNotEmpty() && segment != "." && segment != ".." &&
                segment.none { it == '\\' || it.isISOControl() }
        }
    }

    fun validRef(ref: String): Boolean = ref.isNotBlank() && ref.length <= 1024 &&
        ref.none { it.isISOControl() || it == '\\' } &&
        ref.split('/').none { it == "." || it == ".." }

    fun decode(encoded: String): String? {
        // Bound memory use even if the remote metadata is inconsistent.
        if (encoded.length > ((MAX_BYTES + 2) / 3) * 4 + 16384) return null
        val bytes = try {
            Base64.getDecoder().decode(encoded.filterNot { it == '\n' || it == '\r' })
        } catch (_: IllegalArgumentException) {
            return null
        }
        if (bytes.size > MAX_BYTES || bytes.any { byte ->
                val value = byte.toInt() and 0xff
                value < 32 && value != 9 && value != 10 && value != 13 || value == 127
            }) return null
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            null
        }
    }
}
