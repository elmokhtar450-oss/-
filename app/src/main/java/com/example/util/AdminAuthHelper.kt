package com.example.util

import java.security.MessageDigest

enum class AdminAccessLevel {
    NONE,
    CONTENT_MODERATOR, // moshrf1212: questions, religious info, adhkar, quizzes ONLY
    SUPER_ADMIN        // doctoromar: full platform control
}

object AdminAuthHelper {
    // SHA-256 of full-control passcode
    private const val SUPER_ADMIN_PASSCODE_SHA256 =
        "ead0df69b73cf4d91a7094a79797c3c240cb48c5ab9b2e262699de3304feb26f"

    // SHA-256 of content-only moderator passcode
    private const val CONTENT_MOD_PASSCODE_SHA256 =
        "55e5143ff9d4bce4e46dbb4748539639aa8af1cc5f9acc1bde3458be54ffd026"

    fun resolveAccessLevel(input: String): AdminAccessLevel {
        val candidateHash = sha256Hex(input.trim()).toByteArray(Charsets.UTF_8)
        return when {
            MessageDigest.isEqual(candidateHash, SUPER_ADMIN_PASSCODE_SHA256.toByteArray(Charsets.UTF_8)) ->
                AdminAccessLevel.SUPER_ADMIN
            MessageDigest.isEqual(candidateHash, CONTENT_MOD_PASSCODE_SHA256.toByteArray(Charsets.UTF_8)) ->
                AdminAccessLevel.CONTENT_MODERATOR
            else -> AdminAccessLevel.NONE
        }
    }

    fun verifyPasscode(input: String): Boolean = resolveAccessLevel(input) != AdminAccessLevel.NONE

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
