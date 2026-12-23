package com.koala.studio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Banque de sujets proposés par Claude : le fichier idees.json du dépôt.
 * Les choix de Thomas (gardée, écartée, faite) restent sur le téléphone et ne sont jamais écrasés.
 */
object Banque {
    private const val URL_IDEES = "https://raw.githubusercontent.com/thomasdar-lgtm/koalastudio/main/idees.json"

    suspend fun lire(): List<Idee>? = withContext(Dispatchers.IO) {
        runCatching {
            val c = URL(URL_IDEES).openConnection() as HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = 8000; c.useCaches = false
            c.setRequestProperty("Cache-Control", "no-cache")
            try {
                if (c.responseCode != 200) return@runCatching null
                val o = JSONObject(c.inputStream.bufferedReader().readText())
                with(Stock) { o.getJSONArray("idees").objets() }.mapNotNull { Stock.ideeDe(it, EtatIdee.PROPOSEE) }
            } finally { c.disconnect() }
        }.getOrNull()
    }

    /**
     * Nouvelle idée : ajoutée telle quelle (proposée, ou faite pour un épisode déjà monté).
     * Idée connue : sa fiche est mise à jour, son état ne bouge pas, sauf pour passer à « faite ».
     */
    fun fusionner(locales: List<Idee>, distantes: List<Idee>): List<Idee> {
        val parId = distantes.associateBy { it.id }
        val maj = locales.map { l ->
            val d = parId[l.id] ?: return@map l
            l.copy(
                accroche = d.accroche.ifBlank { l.accroche }, image = d.image.ifBlank { l.image },
                pourquoi = d.pourquoi.ifBlank { l.pourquoi }, verifier = d.verifier.ifEmpty { l.verifier },
                etat = if (d.etat == EtatIdee.FAITE) EtatIdee.FAITE else l.etat,
            )
        }
        val connues = locales.map { it.id }.toSet()
        return maj + distantes.filter { it.id !in connues && it.titre.isNotBlank() }
    }
}
