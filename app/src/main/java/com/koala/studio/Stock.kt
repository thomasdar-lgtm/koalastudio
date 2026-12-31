package com.koala.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class Video(
    val id: String,
    val fichier: String,
    val titre: String,
    val description: String = "",
    val episode: Int? = null,
    val version: Int = 1,
    val dureeMs: Long = 0,
    val octets: Long = 0,
    val ajout: Long = 0,
    /** Date de publication, null tant qu'elle est à publier. */
    val publiee: Long? = null,
    /** Nom du .zip des fichiers sources (peut être commun à plusieurs vidéos). */
    val sources: String? = null,
    val vignetteMs: Long = 1500,
)

enum class EtatIdee { PROPOSEE, A_FAIRE, FAITE, ECARTEE }
data class Idee(
    val id: String, val titre: String, val note: String, val etat: EtatIdee,
    /** Rempli par Claude (banque de sujets) : la phrase d'ouverture, ce qu'on voit, pourquoi ça accroche, ce qu'il reste à vérifier. */
    val accroche: String = "", val image: String = "", val pourquoi: String = "", val verifier: List<String> = emptyList(),
)
data class Contenu(val videos: List<Video> = emptyList(), val idees: List<Idee> = Depart.idees)

/**
 * Tout est dans [dossier], le stockage privé de l'appli : les vidéos, les .zip de sources et le carnet « koalastudio.json ».
 * Aucun nettoyage du téléphone ne peut y toucher. [ancien] est le dossier public Movies/Koalastudio des versions 1.0.x, vidé au premier lancement.
 */
class Stock(private val ctx: Context, val dossier: File, val ancien: File? = null) {
    private val carnet = File(dossier, "koalastudio.json")
    private val secours = File(dossier, "koalastudio.ancien.json")
    private val vignettes = File(ctx.filesDir, "vignettes")

    fun fichier(v: Video) = trouver(v.fichier)

    /** Un fichier pas encore déménagé (manque de place, par exemple) reste utilisable là où il est. */
    fun trouver(nom: String): File {
        val f = File(dossier, nom)
        if (f.exists() || ancien == null) return f
        return File(ancien, nom).takeIf { it.exists() } ?: f
    }

    private var menage = false

    /** Enlève les copies interrompues par un arrêt de l'appli. */
    private fun menage() {
        if (menage) return
        menage = true
        dossier.listFiles { f -> f.name.endsWith(".part") }?.forEach { it.delete() }
    }

    private val anciensCarnets = listOf("koalastudio.json", "koalastudio.ancien.json").map { File(ancien ?: dossier, it) }
    private fun anciensFichiers(): List<File> = ancien?.listFiles { f -> f.isFile && !f.name.startsWith(".") && (f.extension.lowercase() in VIDEOS || f.extension.equals("zip", true)) }.orEmpty().toList()
    fun aDemenager() = ancien != null && (anciensCarnets.any { it.exists() } || anciensFichiers().isNotEmpty())

    /** Déplace tout l'ancien dossier. Chaque fichier n'est effacé qu'une fois sa copie complète ; interrompu, ça reprend au lancement suivant. */
    fun demenager(avance: (Float) -> Unit = {}) {
        val vieux = ancien ?: return
        dossier.mkdirs()
        anciensCarnets.firstNotNullOfOrNull { lire(it) }?.let { a ->
            val n = lire(carnet) ?: lire(secours)
            enregistrer(if (n == null) a else n.copy(videos = n.videos + a.videos.filter { v -> n.videos.none { it.id == v.id } }))
        }
        val l = anciensFichiers()
        val total = l.sumOf { it.length() }.coerceAtLeast(1)
        var fait = 0L
        for (f in l) {
            val but = File(dossier, f.name)
            // Même nom et même taille : déjà copié lors d'un déménagement interrompu
            if (but.exists() && but.length() == f.length()) fait += f.length()
            else {
                val part = File(dossier, ".${UUID.randomUUID()}.part")
                try {
                    f.inputStream().use { e ->
                        part.outputStream().use { s ->
                            val b = ByteArray(256 * 1024)
                            while (true) {
                                val n = e.read(b)
                                if (n < 0) break
                                s.write(b, 0, n); fait += n
                                avance((fait.toFloat() / total).coerceAtMost(1f))
                            }
                            s.fd.sync()
                        }
                    }
                    check(part.length() == f.length()) { "Copie incomplète" }
                    check(part.renameTo(if (but.exists()) Noms.libre(dossier, f.name) else but)) { "Copie impossible" }
                } finally { part.delete() }
            }
            f.delete()
        }
        anciensCarnets.forEach { it.delete() }
        vieux.listFiles { f -> f.name.endsWith(".part") || f.name == "koalastudio.json.tmp" }?.forEach { it.delete() }
        vieux.delete()
    }

    /** Lit le carnet et ajoute les vidéos du dossier qu'il ne connaît pas. */
    fun charger(): Contenu {
        dossier.mkdirs()
        menage()
        val lu = lire(carnet) ?: lire(secours) ?: Contenu()
        val connus = lu.videos.map { it.fichier }.toSet()
        val nouveaux = dossier.listFiles { f -> f.isFile && f.extension.lowercase() in VIDEOS && f.name !in connus }.orEmpty()
            .sortedBy { it.name }.map { decrire(it) }
        val tout = lu.copy(videos = nouveaux + lu.videos)
        if (nouveaux.isNotEmpty()) enregistrer(tout)
        return tout
    }

    private fun lire(f: File): Contenu? = runCatching {
        val o = JSONObject(f.readText())
        Contenu(
            o.getJSONArray("videos").objets().map {
                Video(
                    it.getString("id"), it.getString("fichier"), it.getString("titre"), it.optString("description"),
                    if (it.has("episode")) it.getInt("episode") else null, it.optInt("version", 1), it.optLong("dureeMs"), it.optLong("octets"),
                    it.optLong("ajout"), if (it.has("publiee")) it.getLong("publiee") else null,
                    if (it.has("sources")) it.getString("sources") else null, it.optLong("vignetteMs", 1500),
                )
            },
            o.getJSONArray("idees").objets().mapNotNull { ideeDe(it) },
        )
    }.getOrNull()

    private val verrou = Any()

    /** Écrit à côté puis remplace, pour ne jamais laisser un carnet à moitié écrit. */
    fun enregistrer(c: Contenu) = synchronized(verrou) {
        val o = JSONObject()
            .put("videos", JSONArray(c.videos.map { v ->
                JSONObject().put("id", v.id).put("fichier", v.fichier).put("titre", v.titre).put("description", v.description)
                    .put("version", v.version).put("dureeMs", v.dureeMs).put("octets", v.octets).put("ajout", v.ajout).put("vignetteMs", v.vignetteMs)
                    .apply { v.episode?.let { put("episode", it) }; v.publiee?.let { put("publiee", it) }; v.sources?.let { put("sources", it) } }
            }))
            .put("idees", JSONArray(c.idees.map { jsonDe(it) }))
        dossier.mkdirs()
        val neuf = File(dossier, "koalastudio.json.tmp")
        neuf.writeText(o.toString(1))
        if (lire(carnet) != null) { secours.delete(); carnet.renameTo(secours) }
        if (!neuf.renameTo(carnet)) { carnet.delete(); check(neuf.renameTo(carnet)) { "Carnet impossible à enregistrer" } }
    }

    fun decrire(f: File): Video {
        val n = Noms.lire(f.name)
        val connu = n.episode?.let { Depart.episodes[it] }
        val fiche = Fiche.lire(f)?.let { runCatching { JSONObject(it) }.getOrNull() }
        return Video(
            id = UUID.randomUUID().toString(), fichier = f.name,
            titre = fiche?.optString("titre")?.ifBlank { null } ?: connu?.titre ?: n.titre,
            description = fiche?.optString("description")?.ifBlank { null } ?: connu?.description ?: "",
            episode = n.episode, version = n.version, dureeMs = dureeDe(f), octets = f.length(), ajout = System.currentTimeMillis(),
            vignetteMs = fiche?.optLong("vignette", 1500) ?: connu?.vignetteMs ?: 1500,
        )
    }

    private fun dureeDe(f: File): Long = runCatching {
        val m = MediaMetadataRetriever()
        try { m.setDataSource(f.path); m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0 } finally { m.release() }
    }.getOrDefault(0)

    fun nomDe(u: Uri): String = runCatching {
        ctx.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() ?: u.lastPathSegment?.substringAfterLast('/') ?: "video.mp4"

    /** Copie un fichier reçu dans le dossier, sous un nom libre. Une copie interrompue ne laisse rien. */
    fun copier(u: Uri, nom: String, avance: (Float) -> Unit = {}): File {
        dossier.mkdirs()
        val fin = Noms.libre(dossier, nom)
        val part = File(dossier, ".${UUID.randomUUID()}.part")
        try {
            val total = runCatching { ctx.contentResolver.openAssetFileDescriptor(u, "r")?.use { it.length } }.getOrNull() ?: -1
            val lu = checkNotNull(ctx.contentResolver.openInputStream(u)) { "Fichier illisible" }
            lu.use { e ->
                part.outputStream().use { s ->
                    val b = ByteArray(256 * 1024)
                    var fait = 0L
                    while (true) {
                        val n = e.read(b)
                        if (n < 0) break
                        s.write(b, 0, n); fait += n
                        if (total > 0) avance((fait.toFloat() / total).coerceAtMost(1f))
                    }
                }
            }
            check(part.length() > 0) { "Fichier vide" }
            check(part.renameTo(fin)) { "Copie impossible" }
            return fin
        } finally { part.delete() }
    }

    fun fichierVignette(v: Video) = File(vignettes, "${v.id}-${v.octets}.jpg")

    /** Une à la fois : extraire plusieurs images en même temps sature le décodeur vidéo. */
    @Synchronized
    fun vignette(v: Video): Bitmap? {
        val f = fichierVignette(v)
        if (f.exists()) BitmapFactory.decodeFile(f.path)?.let { return it }
        return runCatching {
            val m = MediaMetadataRetriever()
            val b = try {
                m.setDataSource(fichier(v).path)
                val t = v.vignetteMs.coerceIn(0, maxOf(0, v.dureeMs - 300)) * 1000
                m.getScaledFrameAtTime(t, MediaMetadataRetriever.OPTION_CLOSEST, 480, 854)
            } finally { m.release() }
            b?.also { vignettes.mkdirs(); f.outputStream().use { s -> it.compress(Bitmap.CompressFormat.JPEG, 88, s) } }
        }.getOrNull()
    }

    fun effacerVignette(v: Video) { fichierVignette(v).delete() }

    companion object {
        val VIDEOS = setOf("mp4", "mov", "m4v", "webm", "mkv", "3gp")
        fun JSONArray.objets() = (0 until length()).map { getJSONObject(it) }

        fun ideeDe(o: JSONObject, etatParDefaut: EtatIdee = EtatIdee.A_FAIRE): Idee? = runCatching {
            Idee(
                o.getString("id"), o.optString("titre"), o.optString("note"),
                o.optString("etat").let { e -> EtatIdee.entries.find { it.name == e } } ?: etatParDefaut,
                o.optString("accroche"), o.optString("image"), o.optString("pourquoi"),
                o.optJSONArray("verifier")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty(),
            )
        }.getOrNull()?.takeIf { it.titre.isNotBlank() || it.etat == EtatIdee.FAITE }

        fun jsonDe(i: Idee): JSONObject = JSONObject().put("id", i.id).put("titre", i.titre).put("note", i.note).put("etat", i.etat.name)
            .apply {
                if (i.accroche.isNotBlank()) put("accroche", i.accroche)
                if (i.image.isNotBlank()) put("image", i.image)
                if (i.pourquoi.isNotBlank()) put("pourquoi", i.pourquoi)
                if (i.verifier.isNotEmpty()) put("verifier", JSONArray(i.verifier))
            }
    }
}
