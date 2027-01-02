package com.seniorenlauncher.remote

import java.text.Normalizer

/**
 * English, French and Spanish names for the remote commands. Each command keeps its original (Dutch) keyword, which
 * [RemoteCommands] and the Nanny app use; [canonical] turns "#WHERE" or "#OÙ" into "#WAAR" before anything
 * else looks at the command, so the PIN rules and the handlers stay the same for every language.
 *
 * Only the keyword is translated, and only when it matches a whole alias: "#WHERE" becomes "#WAAR", but
 * "#WHEREVER" is left alone. Accents, apostrophes and hyphens don't matter ("#AUJOURD'HUI", "#HAUT-PARLEUR").
 * The words after the keyword are kept as typed; ON and OFF work in every language.
 */
object CommandAliases {

    /** Original keyword -> its English, French and Spanish names. */
    internal val ALIASES: Map<String, List<String>> = mapOf(
        // Information and finding the phone (no PIN)
        "#WAAR" to listOf("#WHERE", "#LOCATION", "#OU", "#POSITION", "#DONDE", "#UBICACION"),
        "#STATUS" to listOf("#ETAT", "#ESTADO"),
        "#STAPPEN" to listOf("#STEPS", "#PAS", "#PASOS"),
        "#INFO_PLUS" to listOf("#INFO"),
        "#NETWERK" to listOf("#NETWORK", "#RESEAU", "#RED"),
        "#PRIVACY" to listOf("#CONFIDENTIALITE", "#PRIVACIDAD"),
        "#LAATSTE_OPROEP" to listOf("#LAST_CALL", "#DERNIER_APPEL", "#ULTIMA_LLAMADA"),
        "#AGENDA_VANDAAG" to listOf("#TODAY", "#AUJOURDHUI", "#HOY"),
        "#WEKKERS_LIJST" to listOf("#ALARMS", "#REVEILS", "#ALARMAS"),
        "#APP_LIJST" to listOf("#APPS", "#APPLIS", "#APLICACIONES"),
        "#HULP" to listOf("#AIDE", "#AYUDA"),
        "#PING" to listOf("#OK", "#CAVA", "#TODO_BIEN"),
        "#BEL_TERUG" to listOf("#CALLBACK", "#CALL_ME", "#RAPPELER", "#RAPPELLE_MOI", "#LLAMAME", "#DEVOLVER_LLAMADA"),
        "#LAMP" to listOf("#LIGHT", "#LAMPE", "#LINTERNA"),
        "#KNIPPER" to listOf("#BLINK", "#CLIGNOTER", "#PARPADEAR"),
        "#ZOEK" to listOf("#FIND", "#RING", "#TROUVER", "#SONNER", "#BUSCAR", "#SONAR"),
        "#GELUID" to listOf("#LOUD", "#FORT", "#FUERTE"),
        // Changes (need the PIN)
        "#LAMP_AUTO" to listOf("#LIGHT_AUTO", "#LAMPE_AUTO", "#LINTERNA_AUTO"),
        "#SPEAKER" to listOf("#HAUT_PARLEUR", "#ALTAVOZ"),
        "#STIL" to listOf("#SILENT", "#SILENCE", "#SILENCIO"),
        "#UPGRADE" to listOf("#UPDATE", "#MISE_A_JOUR", "#ACTUALIZAR"),
        "#LETTER" to listOf("#TEXT_SIZE", "#TAILLE", "#TAMANO"),
        "#THEMA" to listOf("#THEME", "#TEMA"),
        "#VERWIJDER_CONTACT" to listOf("#DELETE_CONTACT", "#SUPPRIMER_CONTACT", "#BORRAR_CONTACTO"),
        "#NOTIFICATIES_WEG" to listOf("#CLEAR_NOTIFICATIONS", "#EFFACER_NOTIFICATIONS", "#BORRAR_NOTIFICACIONES"),
        "#VEILIG" to listOf("#SAFE", "#ANTISCAM", "#ANTIFRAUDE", "#SEGURO", "#ANTIESTAFAS"),
        "#BLOKKEER" to listOf("#BLOCK", "#BLOQUER", "#BLOQUEAR"),
        "#SCHERM_TIJD" to listOf("#SCREEN_TIMEOUT", "#DELAI_ECRAN", "#TIEMPO_PANTALLA"),
        "#SOS_NU" to listOf("#SOS_NOW", "#SOS_MAINTENANT", "#SOS_AHORA"),
        "#SOS_STOP" to listOf("#STOP_SOS", "#ARRETER_SOS", "#PARAR_SOS"),
        "#SOS_BALK" to listOf("#SOS_BAR", "#BARRE_SOS", "#BARRA_SOS"),
        "#VAL" to listOf("#FALL", "#CHUTE", "#CAIDA"),
        "#ACCU" to listOf("#BATTERY_SMS", "#SMS_BATTERIE", "#SMS_BATERIA"),
        "#HOME_SLOT" to listOf("#LOCK_HOME", "#VERROU_ACCUEIL", "#BLOQUEO_INICIO"),
        "#RESTART" to listOf("#REDEMARRER", "#REINICIAR"),
        "#RADIO_STOP" to listOf("#ARRET_RADIO", "#PARAR_RADIO"),
        "#OPEN" to listOf("#OUVRIR", "#ABRIR"),
        "#WEKKER" to listOf("#ALARM", "#REVEIL", "#ALARMA"),
        "#MEDICIJN" to listOf("#MEDICATION", "#MEDS", "#MEDICAMENT", "#MEDICAMENTO", "#MEDICINA"),
        "#VOORRAAD" to listOf("#STOCK", "#EXISTENCIAS"),
        "#AGENDA" to listOf("#EVENT", "#RDV", "#RENDEZ_VOUS", "#CITA"),
        "#BERICHT" to listOf("#MESSAGE", "#MENSAJE"),
        "#HELDER" to listOf("#BRIGHTNESS", "#LUMINOSITE", "#BRILLO"),
        "#VOLUME_VAST" to listOf("#KEEP_VOLUME", "#GARDER_VOLUME", "#MANTENER_VOLUMEN"),
        "#SLOT" to listOf("#LOCK", "#VERROU", "#BLOQUEO"),
        "#PIN" to listOf("#NIP"),
        "#CONTACT" to listOf("#CONTACTO"),
        "#CONTACTEN" to listOf("#CONTACTS", "#LISTE_CONTACTS", "#CONTACTOS"),
        "#CONTACT_WIJZIG" to listOf("#CHANGE_CONTACT", "#MODIFIER_CONTACT", "#CAMBIAR_CONTACTO"),
        "#CONTACT_WEG" to listOf("#REMOVE_CONTACT", "#RETIRER_CONTACT", "#QUITAR_CONTACTO"),
        "#CONTACT_PLAATS" to listOf("#MOVE_CONTACT", "#DEPLACER_CONTACT", "#MOVER_CONTACTO"),
        "#CONTACT_SOS" to listOf("#SOS_CONTACT", "#CONTACTO_SOS"),
        "#CONTACT_FOTO" to listOf("#CONTACT_PHOTO", "#CONTACTO_FOTO"),
        "#WEKKER_WEG" to listOf("#REMOVE_ALARM", "#SUPPRIMER_REVEIL", "#QUITAR_ALARMA"),
        "#GEBLOKKEERD" to listOf("#BLOCKED", "#BLOQUES", "#BLOQUEADOS"),
        "#DEBLOKKEER" to listOf("#UNBLOCK", "#DEBLOQUER", "#DESBLOQUEAR"),
        "#VOLUME" to listOf("#VOLUMEN"),
        "#VOLUME_MEDIA" to listOf("#VOLUMEN_MULTIMEDIA"),
    )

    private val LOOKUP: Map<String, String> = buildMap {
        for ((original, names) in ALIASES) for (name in names) {
            check(put(name, original) == null) { "alias $name is used twice" }
        }
    }

    /** "#Où est-il" stays as is (unknown keyword); "#où" -> "#WAAR"; "#Block 0612" -> "#BLOKKEER 0612". */
    fun canonical(command: String): String {
        val trimmed = command.trim()
        val keyword = trimmed.substringBefore(' ')
        val original = LOOKUP[normalize(keyword)] ?: return trimmed
        val rest = trimmed.substring(keyword.length)
        return original + rest
    }

    /** Upper case, without accents, apostrophes or hyphens: "#Haut-Parleur" -> "#HAUT_PARLEUR". */
    internal fun normalize(keyword: String): String =
        Normalizer.normalize(keyword, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("['’]"), "")
            .replace('-', '_')
            .uppercase()
}
