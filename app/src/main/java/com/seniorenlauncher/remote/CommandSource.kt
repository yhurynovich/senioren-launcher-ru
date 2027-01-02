package com.seniorenlauncher.remote

import com.seniorenlauncher.util.PhoneMatch

/** Where a remote command came from, and so where its replies go. */
sealed class CommandSource {
    /** The encrypted connection ([SecureChannel]) it came by; replies then go back encrypted too. Null: plain text. */
    abstract val sealedBy: String?

    /** The same sender, by connection [id]. */
    fun sealed(id: String): CommandSource = when (this) {
        is Sms -> copy(sealedBy = id)
        is Telegram -> copy(sealedBy = id)
    }

    /** An SMS from [number]. SMS senders can be faked: changes need the PIN (see [RemoteCommands]). */
    data class Sms(val number: String, override val sealedBy: String? = null) : CommandSource()

    /**
     * A private Telegram message. [phone] is the sender's number as Telegram reports it (digits, empty when
     * they hide it); [chatId] is the private chat (== [userId]).
     */
    data class Telegram(
        val chatId: Long, val userId: Long, val phone: String, override val sealedBy: String? = null,
        /** The command came under a photo: downloads it and gives its file (null: failed). */
        val photo: (suspend () -> String?)? = null
    ) : CommandSource()

    /** For logs, without the whole number. */
    fun describe(): String = when (this) {
        is Sms -> "SMS ${PhoneMatch.mask(number)}"
        is Telegram -> "Telegram user ${PhoneMatch.mask(userId.toString())}"
    } + if (sealedBy != null) ", encrypted" else ""
}
