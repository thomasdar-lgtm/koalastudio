package com.koala.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w393dp-h852dp-xxhdpi")
class EssaisTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var dossier: File

    @Before
    fun vider() {
        Acces.essai = true
        dossier = Etat(ctx, kotlinx.coroutines.MainScope()).stock.dossier
        dossier.deleteRecursively(); dossier.mkdirs(); ancien.deleteRecursively()
    }
    private val ancien get() = Etat(ctx, kotlinx.coroutines.MainScope()).stock.ancien!!

    @Test
    fun stockagePrive() { assertTrue(dossier.path.startsWith(ctx.filesDir.path)) }

    @Test
    fun demenagement() {
        // Une installation 1.0.x : vidéos, sources et carnet dans le dossier public
        ancien.mkdirs()
        val vieux = Stock(ctx, ancien)
        File(ancien, "Episode_3_Brique_de_lait_v1.mp4").writeBytes(ByteArray(600_000) { (it % 91).toByte() })
        File(ancien, "Episode_2_Atari_v4.mp4").writeBytes(ByteArray(5000) { 7 }); File(ancien, "s.zip").writeText("zip")
        val c = vieux.charger().let { c -> c.copy(videos = c.videos.map { it.copy(titre = "T${it.episode}", publiee = 9, sources = "s.zip") }) }
        vieux.enregistrer(c)
        // Déménagement précédent interrompu : une copie complète, une à moitié écrite
        File(ancien, "Episode_2_Atari_v4.mp4").copyTo(File(dossier, "Episode_2_Atari_v4.mp4")); File(dossier, ".x.part").writeText("bout")
        ecran { e ->
            assertEquals(c.videos.toSet(), e.videos.toSet())
            assertEquals(600_000L, File(dossier, "Episode_3_Brique_de_lait_v1.mp4").length()); assertTrue(File(dossier, "s.zip").exists())
            assertFalse(ancien.exists()); assertNull(e.occupe)
            assertFalse(dossier.listFiles()!!.any { it.name.endsWith(".part") })
        }
    }

    @Test
    fun ficheRetrouvee() {
        val f = video("Episode_3_Brique_de_lait_v1.mp4")
        val s = Stock(ctx, dossier); val c = s.charger()
        s.enregistrer(c.copy(videos = c.videos.map { it.copy(titre = "Mon titre", publiee = 5) })); f.delete()
        val src = File(ctx.cacheDir, "Episode_3_Brique_de_lait_v2.mp4").apply { writeBytes(ByteArray(4000) { 2 }) }
        ecran { e -> assertTrue(e.videos.isEmpty()); e.recevoir(listOf(Uri.fromFile(src))) }
        ecran { e -> val v = e.videos.single(); assertEquals("Mon titre", v.titre); assertEquals(5L, v.publiee); assertEquals(2, v.version) }
    }

    private fun video(nom: String, fiche: String? = null) = File(dossier, nom).apply { writeBytes(ByteArray(3000) { 1 } + (fiche?.let { (Fiche.MARQUE + it).toByteArray() } ?: ByteArray(0))) }

    @Test
    fun noms() {
        assertEquals(InfosNom(3, "Brique de lait", 1), Noms.lire("Episode_3_Brique_de_lait_v1.mp4"))
        assertEquals(InfosNom(2, "Atari", 4), Noms.lire("Episode_2_Atari_v4 (1).mp4"))
        assertEquals(InfosNom(null, "Vacances 2026", 1), Noms.lire("vacances 2026.mp4"))
        assertEquals("1:12", duree(71_900)); assertEquals("0:05", duree(5_000)); assertEquals("49 Mo", poids(48_784_396L + 2_300_000))
    }

    @Test
    fun fiche() {
        val f = video("Episode_9_Test_v1.mp4", """{"titre":"Les étiquettes","description":"Été ✨ #prix","vignette":4000}""")
        val v = Stock(ctx, dossier).decrire(f)
        assertEquals("Les étiquettes", v.titre); assertEquals("Été ✨ #prix", v.description); assertEquals(4000L, v.vignetteMs)
        assertNull(Fiche.lire(video("sans.mp4")))
    }

    @Test
    fun carnet() {
        val s = Stock(ctx, dossier)
        video("Episode_3_Brique_de_lait_v1.mp4")
        val c = s.charger()
        assertEquals("La brique de lait", c.videos.single().titre)
        assertTrue(c.videos.single().description.contains("#lait"))
        val v = c.videos.single().copy(publiee = 5, sources = "a.zip", titre = "Autre")
        s.enregistrer(c.copy(videos = listOf(v), idees = c.idees.drop(1)))
        val relu = Stock(ctx, dossier).charger()
        assertEquals(v, relu.videos.single()); assertEquals(c.idees.drop(1), relu.idees)
        // Carnet abîmé : on repart de la copie précédente
        s.enregistrer(relu)
        File(dossier, "koalastudio.json").writeText("{abîmé")
        assertEquals("Autre", Stock(ctx, dossier).charger().videos.single().titre)
    }

    @Test
    fun copie() {
        val s = Stock(ctx, dossier)
        val src = File(ctx.cacheDir, "src.mp4").apply { writeBytes(ByteArray(700_000) { (it % 97).toByte() }) }
        val a = s.copier(Uri.fromFile(src), "x.mp4"); val b = s.copier(Uri.fromFile(src), "x.mp4")
        assertTrue(a.readBytes().contentEquals(src.readBytes())); assertEquals("x (2).mp4", b.name)
        assertTrue(runCatching { s.copier(Uri.fromFile(File("/inexistant")), "y.mp4") }.isFailure)
        assertFalse(dossier.listFiles()!!.any { it.name.endsWith(".part") || it.name == "y.mp4" })
    }

    @Test
    fun remplacerEtSupprimer() {
        video("Episode_3_Brique_de_lait_v1.mp4"); video("Episode_3_Brique_de_lait_v2.mp4"); File(dossier, "s.zip").writeText("zip")
        ecran { e ->
            val v1 = e.videos.first { it.version == 1 }; val v2 = e.videos.first { it.version == 2 }
            e.modifier(v1.id) { it.copy(titre = "Mon titre", sources = "s.zip") }
            e.remplacer(e.video(v1.id)!!, v2)
            val reste = e.videos.single()
            assertEquals("Mon titre", reste.titre); assertEquals(2, reste.version)
            assertFalse(File(dossier, "Episode_3_Brique_de_lait_v1.mp4").exists()); assertTrue(e.stock.fichier(reste).exists())
            e.supprimer(reste)
            assertTrue(e.videos.isEmpty()); assertFalse(File(dossier, "s.zip").exists()); assertFalse(e.stock.fichier(reste).exists())
        }
    }

    // ---- Captures ----

    private fun attendre() = repeat(10) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(60)); Thread.sleep(120) }

    private fun ecran(capture: String? = null, f: (Etat) -> Unit) {
        val sc = ActivityScenario.launch(MainActivity::class.java)
        attendre()
        sc.onActivity { f(it.etat) }
        attendre()
        if (capture != null) sc.onActivity { a ->
            val d = a.window.decorView
            val b = Bitmap.createBitmap(d.width, d.height, Bitmap.Config.ARGB_8888)
            d.draw(Canvas(b))
            File("build/shots").apply { mkdirs() }.let { File(it, "$capture.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        sc.close()
    }

    private fun exemple() {
        val s = Stock(ctx, dossier)
        listOf("Episode_1_echasses_v2.mp4", "Episode_2_Atari_v4.mp4", "Episode_3_Brique_de_lait_v1.mp4").forEach { video(it) }
        File(dossier, "Sources_episodes_1_a_3.zip").writeBytes(ByteArray(9_000_000))
        val c = s.charger()
        val v = c.videos.map { it.copy(dureeMs = if (it.episode == 2) 71_000 else 71_900, sources = "Sources_episodes_1_a_3.zip") }.sortedByDescending { it.episode }
        s.enregistrer(c.copy(videos = v))
        v.forEach { x -> s.fichierVignette(x).apply { parentFile!!.mkdirs() }.writeBytes(javaClass.getResourceAsStream("/ep${x.episode}.jpg")!!.readBytes()) }
    }

    @Test fun ecranVideos() { exemple(); ecran("1-videos") {} }
    @Test fun ecranFiche() { exemple(); ecran("2-fiche") { e -> e.ouverte = e.videos.first { it.episode == 3 }.id } }
    @Test fun ecranIdees() { ecran("3-idees") { it.onglet = 1 } }
    @Test fun ecranPublie() { exemple(); ecran("4-publiees") { e -> e.modifier(e.videos.last().id) { it.copy(publiee = 1_797_700_000_000) } } }
    @Test fun ecranVide() { ecran("5-vide") {} }
    @Test fun ecranAcces() { Acces.essai = false; ancien.mkdirs(); ecran("6-acces") {} }
}
