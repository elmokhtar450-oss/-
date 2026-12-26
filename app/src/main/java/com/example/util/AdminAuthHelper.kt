package com.example.util

import java.security.MessageDigest

object AdminAuthHelper {
    private const val UNIFIED_PASSCODE_SHA256 =
        "5028b78cbb042126631b85db28e678d1519b4e7b37c8428d9640fc5dff49c1d3"

    fun verifyPasscode(input: String): Boolean {
        val candidateHash = sha256Hex(input.trim())
        return MessageDigest.isEqual(
            candidateHash.toByteArray(Charsets.UTF_8),
            UNIFIED_PASSCODE_SHA256.toByteArray(Charsets.UTF_8)
        )
    }

    private fun sha256Hex(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return buildString(bytes.size * 2) {
            bytes.forEach { b ->
                val hex = (b.toInt() and 0xFF).toString(16)
                if (hex.length == 1) append('0')
                append(hex)
            }
        }
    }
}
