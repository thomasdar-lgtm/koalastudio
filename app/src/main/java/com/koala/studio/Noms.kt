package com.koala.studio

import java.io.File
import java.io.RandomAccessFile

/** Ce que le nom d'un fichier dit de la vidéo : « Episode_4_Etiquettes_v2.mp4 » → épisode 4, « Etiquettes », version 2. */
data class InfosNom(val episode: Int?, val titre: String, val version: Int)

object Noms {
    private val COPIE = Regex("""\s*\(\d+\)$""")
    private val VERSION = Regex("""[_\s-]+v(\d+)$""", RegexOption.IGNORE_CASE)
    private val EPISODE = Regex("""^[EeÉé]pisode[_\s-]*(\d+)[_\s-]*""")

    fun lire(fichier: String): InfosNom {
        var b = fichier.substringBeforeLast('.').replace(COPIE, "")
        val v = VERSION.find(b)
        if (v != null) b = b.removeRange(v.range)
        val e = EPISODE.find(b)
        if (e != null) b = b.removeRange(e.range)
        val titre = b.replace('_', ' ').trim().replaceFirstChar { it.uppercase() }
        val n = e?.groupValues?.get(1)?.toIntOrNull()
        return InfosNom(n, titre.ifEmpty { if (n != null) "Épisode $n" else "Vidéo" }, v?.groupValues?.get(1)?.toIntOrNull() ?: 1)
    }

    /** Nom sans caractère gênant, et qui n'existe pas déjà dans le dossier. */
    fun libre(dossier: File, voulu: String): File {
        val propre = voulu.replace(Regex("""[\\/:*?"<>|\u0000-\u001f]"""), "_").trimStart('.').ifBlank { "video.mp4" }
        var f = File(dossier, propre)
        var i = 2
        while (f.exists()) { f = File(dossier, "${propre.substringBeforeLast('.')} ($i).${propre.substringAfterLast('.', "mp4")}"); i++ }
        return f
    }
}

/**
 * Fiche glissée par Claude à la toute fin du .mp4 (boîte « free », ignorée par les lecteurs) :
 * la marque, puis un JSON {titre, description, vignette}, jusqu'à la fin du fichier.
 */
object Fiche {
    const val MARQUE = "KOALASTUDIO1"
    private const val MAX = 16 * 1024

    fun lire(f: File): String? = runCatching {
        RandomAccessFile(f, "r").use { r ->
            val n = minOf(r.length(), MAX.toLong()).toInt()
            val b = ByteArray(n)
            r.seek(r.length() - n)
            r.readFully(b)
            val t = String(b, Charsets.ISO_8859_1)
            val i = t.lastIndexOf(MARQUE)
            if (i < 0) null else String(b, i + MARQUE.length, n - i - MARQUE.length, Charsets.UTF_8).trim()
        }
    }.getOrNull()
}

fun duree(ms: Long): String { val s = (ms + 500) / 1000; return "${s / 60}:${(s % 60).toString().padStart(2, '0')}" }
fun poids(o: Long): String = when {
    o < 1_048_576 -> "${maxOf(1, o / 1024)} Ko"
    else -> "${(o + 524_288) / 1_048_576} Mo"
}
