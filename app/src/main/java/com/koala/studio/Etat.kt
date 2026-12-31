package com.koala.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

fun toast(ctx: Context, msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()

/** Autorisation « accès à tous les fichiers » : demandée une seule fois. */
object Acces {
    /** Forcé par les tests. */
    var essai: Boolean? = null
    fun ok() = essai ?: Environment.isExternalStorageManager()
    fun demander(ctx: Context) {
        val i = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(i) }.onFailure { ctx.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

class Etat(private val ctx: Context, private val scope: CoroutineScope) {
    val stock = Stock(ctx, File(ctx.filesDir, "videos"), File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Koalastudio"))
    val maj = UpdateState()

    /** L'autorisation ne sert plus qu'à vider l'ancien dossier public : sans lui, rien à demander. */
    private fun accesUtile() = Acces.ok() || stock.ancien?.exists() != true
    var acces by mutableStateOf(accesUtile())
    var charge by mutableStateOf(false)
    var contenu by mutableStateOf(Contenu(idees = emptyList()))
    var onglet by mutableStateOf(0)
    /** Vidéo dont la fiche est ouverte. */
    var ouverte by mutableStateOf<String?>(null)
    /** Idée dont la fiche est ouverte. */
    var ideeOuverte by mutableStateOf<String?>(null)
    private var banqueLue = false
    var lecture by mutableStateOf<Video?>(null)
    var occupe by mutableStateOf<String?>(null)
    var avance by mutableStateOf<Float?>(null)
    /** Nouvelle version reçue d'un épisode déjà présent : (ancienne, nouvelle). */
    var doublon by mutableStateOf<Pair<Video, Video>?>(null)
    /** .zip de sources reçu par partage, en attente de rattachement. */
    var zipRecu by mutableStateOf<Uri?>(null)
    private var attente: List<Uri> = emptyList()

    fun video(id: String?) = contenu.videos.find { it.id == id }
    /** Les vidéos dont le fichier a été effacé à la main restent dans le carnet mais ne s'affichent pas. */
    var presentes by mutableStateOf<Set<String>>(emptySet())
    val videos get() = contenu.videos.filter { it.id in presentes }

    fun reprendre() {
        acces = accesUtile()
        if (!acces || occupe != null) return
        val avant = contenu
        scope.launch {
            if (Acces.ok() && withContext(Dispatchers.IO) { stock.aDemenager() }) {
                occupe = "Rangement de tes vidéos dans l'appli…"; avance = null
                val noms = stock.ancien?.listFiles().orEmpty().map { it.path }.toTypedArray()
                runCatching { withContext(Dispatchers.IO) { stock.demenager { avance = it } } }
                    .onFailure { toast(ctx, "Des vidéos n'ont pas pu être rangées dans l'appli : libère de la place, puis relance Koalastudio") }
                // La galerie oublie les fichiers partis
                if (noms.isNotEmpty()) MediaScannerConnection.scanFile(ctx, noms, null, null)
                occupe = null; avance = null
            }
            val r = runCatching { withContext(Dispatchers.IO) { stock.charger().let { c -> c to existants(c) } } }
            // Si quelque chose a été modifié pendant la lecture, c'est la version à l'écran qui compte
            r.onSuccess { (c, p) -> if (contenu === avant) { contenu = c; presentes = p }; charge = true }
                .onFailure { toast(ctx, "Impossible de lire tes vidéos") }
            if (r.isSuccess && attente.isNotEmpty()) { val l = attente; attente = emptyList(); recevoir(l) }
            if (r.isSuccess && !banqueLue) { banqueLue = true; Banque.lire()?.let { d -> val f = Banque.fusionner(contenu.idees, d); if (f != contenu.idees) changer { it.copy(idees = f) } } }
        }
    }

    private fun existants(c: Contenu) = c.videos.filter { stock.fichier(it).exists() }.map { it.id }.toSet()

    private fun changer(f: (Contenu) -> Contenu) {
        val c = f(contenu)
        contenu = c
        presentes = existants(c)
        runCatching { stock.enregistrer(c) }.onFailure { toast(ctx, "Enregistrement impossible : vérifie l'espace libre du téléphone") }
    }

    fun modifier(id: String, f: (Video) -> Video) = changer { c -> c.copy(videos = c.videos.map { if (it.id == id) f(it) else it }) }

    fun partage(i: Intent?) {
        if (i == null) return
        val l = when (i.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> return
        }
        if (l.isEmpty()) return
        if (charge) recevoir(l) else attente = l
    }

    fun recevoir(l: List<Uri>) {
        val (zips, autres) = l.partition { stock.nomDe(it).endsWith(".zip", true) }
        zips.firstOrNull()?.let { if (videos.isEmpty() && autres.isEmpty()) toast(ctx, "Ajoute d'abord une vidéo, puis ses fichiers sources") else zipRecu = it }
        if (autres.isNotEmpty()) ajouter(autres)
    }

    fun ajouter(l: List<Uri>) {
        // Carnet pas encore lu : on attend, sinon on l'écraserait
        if (!charge) { attente = l; return }
        scope.launch {
            var derniere: Video? = null
            var rates = 0
            for (u in l) {
                occupe = "Ajout de la vidéo…"; avance = null
                val v = runCatching {
                    withContext(Dispatchers.IO) {
                        val nom = stock.nomDe(u).let { if (it.substringAfterLast('.', "").lowercase() in Stock.VIDEOS) it else "$it.mp4" }
                        stock.decrire(stock.copier(u, nom) { avance = it })
                    }
                }.getOrNull()
                if (v == null) { rates++; continue }
                val ancienne = v.episode?.let { e -> videos.find { it.episode == e } }
                // Épisode dont le fichier avait été effacé du téléphone : on retrouve sa fiche (titre, description, date de publication)
                val perdue = if (ancienne != null) null else v.episode?.let { e -> contenu.videos.filter { it.episode == e }.let { l -> l.find { it.publiee != null } ?: l.firstOrNull() } }
                if (perdue != null) {
                    val retrouvee = perdue.avec(v)
                    changer { c -> c.copy(videos = c.videos.map { if (it.id == perdue.id) retrouvee else it }) }
                    derniere = retrouvee
                    continue
                }
                changer { it.copy(videos = listOf(v) + it.videos) }
                if (ancienne != null && l.size == 1) doublon = ancienne to v
                derniere = v
            }
            occupe = null; avance = null
            if (rates > 0) toast(ctx, if (rates == 1) "Une vidéo n'a pas pu être ajoutée" else "$rates vidéos n'ont pas pu être ajoutées")
            if (l.size == 1 && doublon == null) derniere?.let { onglet = 0; ouverte = it.id }
        }
    }

    /** Garde le titre, la description et les sources de la fiche existante ; seul le fichier change. */
    fun remplacer(ancienne: Video, nouvelle: Video) {
        doublon = null
        stock.effacerVignette(ancienne)
        val vieux = stock.fichier(ancienne)
        changer { c ->
            c.copy(videos = c.videos.filter { it.id != nouvelle.id }.map {
                if (it.id == ancienne.id) it.avec(nouvelle)
                else it
            })
        }
        vieux.delete()
        onglet = 0; ouverte = ancienne.id
    }

    fun supprimer(v: Video) {
        ouverte = null
        val f = stock.fichier(v)
        if (f.exists() && !f.delete()) { toast(ctx, "Suppression impossible"); return }
        stock.effacerVignette(v)
        changer { c -> c.copy(videos = c.videos.filter { it.id != v.id }) }
        nettoyerSources(v.sources)
    }

    fun attacher(u: Uri, ids: Set<String>) {
        zipRecu = null
        if (ids.isEmpty() || !charge) return
        scope.launch {
            occupe = "Ajout des fichiers sources…"; avance = null
            val f = runCatching { withContext(Dispatchers.IO) { stock.copier(u, stock.nomDe(u).let { if (it.endsWith(".zip", true)) it else "$it.zip" }) { avance = it } } }.getOrNull()
            occupe = null; avance = null
            if (f == null) { toast(ctx, "Les fichiers sources n'ont pas pu être ajoutés"); return@launch }
            val anciens = contenu.videos.filter { it.id in ids }.mapNotNull { it.sources }.toSet()
            changer { c -> c.copy(videos = c.videos.map { if (it.id in ids) it.copy(sources = f.name) else it }) }
            anciens.forEach { nettoyerSources(it) }
        }
    }

    /** Efface un .zip quand plus aucune vidéo ne s'en sert. */
    private fun nettoyerSources(nom: String?) {
        if (nom != null && contenu.videos.none { it.sources == nom }) stock.trouver(nom).delete()
    }

    /** Même fiche, nouveau fichier. */
    private fun Video.avec(n: Video) = copy(fichier = n.fichier, version = n.version, dureeMs = n.dureeMs, octets = n.octets, vignetteMs = n.vignetteMs, ajout = n.ajout)

    fun copier(v: Video) {
        ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Description", v.description))
    }

    private fun uri(f: File) = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)

    private fun envoi(f: File, type: String) = Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri(f))
        .apply { clipData = ClipData.newRawUri(null, uri(f)) }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Ouvre TikTok avec la vidéo, description prête à coller. Sans TikTok, propose les autres applis. */
    fun versTikTok(v: Video) {
        if (v.description.isNotBlank()) { copier(v); toast(ctx, "Description copiée : colle-la dans TikTok") }
        val i = envoi(stock.fichier(v), "video/mp4")
        for (p in listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"))
            if (runCatching { ctx.startActivity(Intent(i).setPackage(p)) }.isSuccess) return
        partager(stock.fichier(v), "video/mp4")
    }

    fun partagerSources(v: Video) { v.sources?.let { partager(stock.trouver(it), "application/zip") } }

    private fun partager(f: File, type: String) {
        if (!f.exists()) { toast(ctx, "Ce fichier n'est plus dans l'appli"); return }
        runCatching { ctx.startActivity(Intent.createChooser(envoi(f, type), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { toast(ctx, "Partage impossible") }
    }

    fun ideeDe(id: String?) = contenu.idees.find { it.id == id }

    /** Copie le message à coller dans Claude. */
    fun monter(i: Idee) {
        ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Sujet", "Monte l'épisode : ${i.titre}"))
        toast(ctx, "Message copié : colle-le dans Claude")
    }

    fun idee(i: Idee) = changer { c -> c.copy(idees = if (c.idees.any { it.id == i.id }) c.idees.map { if (it.id == i.id) i else it } else c.idees + i) }
    fun nouvelleIdee() = Idee(UUID.randomUUID().toString(), "", "", EtatIdee.A_FAIRE)
    fun effacer(i: Idee) { ideeOuverte = null; changer { c -> c.copy(idees = c.idees.filter { it.id != i.id }) } }
}
