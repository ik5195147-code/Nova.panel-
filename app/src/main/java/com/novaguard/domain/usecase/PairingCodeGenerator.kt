package com.novaguard.domain.usecase

import java.security.SecureRandom
import java.util.Random

/** Generates cryptographically random pairing codes and session ids. */
class PairingCodeGenerator(private val random: Random = SecureRandom()) {

    /** Returns a code formatted as XXXX-XXXX using an alphabet without look-alike characters. */
    fun newCode(): String {
        val raw = buildString {
            repeat(CODE_LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
        }
        return raw.substring(0, CODE_LENGTH / 2) + "-" + raw.substring(CODE_LENGTH / 2)
    }

    /** Returns a 128-bit session id as 32 lowercase hex characters. */
    fun newSessionId(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    fun buildQrPayload(sessionId: String, code: String): String =
        "novaguard://pair?v=1&session=$sessionId&code=${code.replace("-", "")}"

    companion object {
        const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        const val CODE_LENGTH = 8
    }
}
