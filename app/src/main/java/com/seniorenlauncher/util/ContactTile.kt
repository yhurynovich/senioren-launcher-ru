package com.seniorenlauncher.util

/** A person as a tile on Home: a tap calls [number]. Kept with the app tiles (AppSettings.appMappings) under an id of its own. */
data class ContactTile(val name: String, val number: String, val photo: String? = null) {
    fun encode() = listOf(number, name.replace('\n', ' '), photo.orEmpty()).joinToString("\n")

    companion object {
        private const val PREFIX = "contact_"
        fun isId(id: String) = id.startsWith(PREFIX)
        fun newId(now: Long = System.currentTimeMillis()) = PREFIX + now
        fun decode(stored: String): ContactTile {
            val parts = stored.split('\n')
            return ContactTile(parts.getOrElse(1) { "" }, parts[0], parts.getOrNull(2)?.ifEmpty { null })
        }
    }
}
