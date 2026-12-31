package com.koala.studio

import android.os.Bundle
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope

class MainActivity : ComponentActivity() {
    val etat by lazy { Etat(applicationContext, lifecycleScope) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        if (savedInstanceState == null) etat.partage(intent)
        setContent { KoalastudioTheme { Appli(etat) } }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        etat.partage(intent)
    }

    override fun onResume() {
        super.onResume()
        etat.reprendre()
    }
}

@Composable
fun Appli(etat: Etat) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { etat.maj.info = runCatching { Updater.check() }.getOrNull() }
    val choisirVideos = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { if (it.isNotEmpty()) etat.ajouter(it) }
    val choisirZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        val v = etat.ouverte
        if (u != null && v != null) etat.attacher(u, setOf(v))
    }
    var edition by remember { mutableStateOf<Idee?>(null) }
    val ouverte = etat.video(etat.ouverte)
    val idee = etat.ideeDe(etat.ideeOuverte)
    val lecture = etat.lecture
    val ajouter = { choisirVideos.launch(arrayOf("video/*")) }

    Box(Modifier.fillMaxSize().background(Fond)) {
        when {
            !etat.acces -> Autoriser { Acces.demander(ctx) }
            lecture != null -> Lecteur(etat, lecture)
            idee != null -> {
                BackHandler { etat.ideeOuverte = null }
                Box(Modifier.fillMaxSize().safeDrawingPadding()) { FicheIdee(etat, idee) { edition = it } }
            }
            ouverte != null -> {
                BackHandler { etat.ouverte = null }
                Box(Modifier.fillMaxSize().safeDrawingPadding()) { EcranFiche(etat, ouverte) { choisirZip.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) } }
            }
            else -> {
                BackHandler(etat.onglet == 1) { etat.onglet = 0 }
                Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    UpdateBanner(etat.maj)
                    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(buildAnnotatedString { append("Koala"); withStyle(SpanStyle(color = Yellow)) { append("studio") } }, Modifier.weight(1f), fontSize = 28.sp, fontWeight = FontWeight.Black, letterSpacing = (-.6).sp)
                        BoutonIcone(R.drawable.ic_plus, if (etat.onglet == 0) "Ajouter une vidéo" else "Ajouter une idée", Yellow, Navy) {
                            if (etat.onglet == 0) ajouter() else edition = etat.nouvelleIdee()
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        if (etat.charge) { if (etat.onglet == 0) EcranVideos(etat, ajouter) else EcranIdees(etat, edition) { edition = it } }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Trait))
                    Row(Modifier.fillMaxWidth().background(Navy).navigationBarsPadding().height(64.dp)) {
                        Onglet("Vidéos", R.drawable.ic_film, etat.onglet == 0, Modifier.weight(1f)) { etat.onglet = 0 }
                        Onglet("Idées", R.drawable.ic_idee, etat.onglet == 1, Modifier.weight(1f)) { etat.onglet = 1 }
                    }
                }
            }
        }
    }

    if (idee != null) EditionIdee(etat, edition) { edition = it }
    etat.occupe?.let { Occupe(it, etat.avance) }
    etat.doublon?.let { (a, n) ->
        val garder = { etat.doublon = null; etat.onglet = 0; etat.ouverte = n.id }
        Fenetre("Remplacer l'ancienne version ?", garder, {
            Bouton("Garder les deux", plein = false) { garder() }
            Bouton("Remplacer") { etat.remplacer(a, n) }
        }) {
            Text("Tu as déjà « ${a.titre} » (v${a.version}). La nouvelle vidéo est la v${n.version}. En remplaçant, tu gardes le titre et la description ; l'ancienne vidéo est effacée du téléphone.", color = Doux, fontSize = 15.sp, lineHeight = 21.sp)
        }
    }
    etat.zipRecu?.let { u -> if (etat.charge && etat.occupe == null && etat.doublon == null) Rattacher(etat, u) }
}

@Composable
private fun Onglet(texte: String, icone: Int, actif: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = if (actif) Yellow else Gris
    Column(modifier.fillMaxSize().clickable(role = Role.Tab, onClick = onClick), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Ic(icone, c, 24.dp)
        Spacer(Modifier.height(4.dp))
        Text(texte, color = c, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun Autoriser(demander: () -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(92.dp).carte(28.dp), contentAlignment = Alignment.Center) { Ic(R.drawable.ic_dossier, Yellow, 46.dp) }
        Spacer(Modifier.height(22.dp))
        Text("Tes vidéos à l'abri", fontSize = 23.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text("Koalastudio va ranger tes vidéos dans son propre stockage. Active « Autoriser l'accès à tous les fichiers », puis reviens ici.", color = Doux, fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Bouton("Autoriser l'accès", Modifier.fillMaxWidth(), onClick = demander)
    }
}

/** Un même .zip peut servir à plusieurs vidéos : on coche celles qu'il concerne. */
@Composable
private fun Rattacher(etat: Etat, u: android.net.Uri) {
    var choisies by remember(u) { mutableStateOf(setOf<String>()) }
    Fenetre("Fichiers sources de…", { etat.zipRecu = null }, {
        Bouton("Annuler", plein = false) { etat.zipRecu = null }
        Bouton("Ajouter", actif = choisies.isNotEmpty()) { etat.attacher(u, choisies) }
    }) {
        Text("Coche la ou les vidéos concernées.", color = Gris, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        etat.videos.forEach { v ->
            val oui = v.id in choisies
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Checkbox) { choisies = if (oui) choisies - v.id else choisies + v.id }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(if (oui) Yellow else Color.Transparent).border(2.dp, Yellow, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) { if (oui) Ic(R.drawable.ic_coche, Navy, 18.dp) }
                Spacer(Modifier.width(14.dp))
                Text(v.titre, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun Lecteur(etat: Etat, v: Video) {
    BackHandler { etat.lecture = null }
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { c ->
                VideoView(c).apply {
                    setMediaController(MediaController(c).also { it.setAnchorView(this) })
                    setOnErrorListener { _, _, _ -> toast(c, "Lecture impossible"); etat.lecture = null; true }
                    setVideoPath(etat.stock.fichier(v).path)
                    setOnPreparedListener { start() }
                }
            },
            onRelease = { it.stopPlayback() },
        )
        Box(Modifier.align(Alignment.TopStart).safeDrawingPadding().padding(8.dp)) { BoutonIcone(R.drawable.ic_fermer, "Fermer", Navy.copy(alpha = .6f)) { etat.lecture = null } }
    }
}
