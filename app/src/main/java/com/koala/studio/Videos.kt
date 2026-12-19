package com.koala.studio

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun jour(t: Long): String = SimpleDateFormat("d MMMM", Locale.FRENCH).format(Date(t))

@Composable
fun Vignette(etat: Etat, v: Video, modifier: Modifier) {
    val image by produceState<ImageBitmap?>(null, v.id, v.octets) { value = withContext(Dispatchers.IO) { etat.stock.vignette(v)?.asImageBitmap() } }
    Box(modifier.background(Carte), contentAlignment = Alignment.Center) {
        val i = image
        if (i != null) Image(i, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, -.2f))
        else Ic(R.drawable.ic_film, Trait, 44.dp)
    }
}

@Composable
fun EcranVideos(etat: Etat, ajouter: () -> Unit) {
    val (publiees, aPublier) = etat.videos.partition { it.publiee != null }
    LazyVerticalGrid(
        GridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp, 18.dp, 18.dp, 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "t1", span = { GridItemSpan(maxLineSpan) }) { Titre("À publier", aPublier.size) }
        items(aPublier, key = { it.id }) { v -> CarteVideo(etat, v) }
        item(key = "plus") {
            Column(
                Modifier.fillMaxWidth().aspectRatio(9f / 13.5f).clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button, onClick = ajouter)
                    .drawBehind { drawRoundRect(Color(0xFF3A4F85), cornerRadius = CornerRadius(18.dp.toPx()), style = Stroke(4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())))) },
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Ic(R.drawable.ic_plus, Yellow, 32.dp)
                Spacer(Modifier.height(10.dp))
                Text("Ajouter\nune vidéo", color = Doux, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center)
            }
        }
        if (publiees.isNotEmpty()) {
            item(key = "t2", span = { GridItemSpan(maxLineSpan) }) { Box(Modifier.padding(top = 10.dp)) { Titre("Publiées", publiees.size) } }
            items(publiees.sortedByDescending { it.publiee }, key = { it.id }) { v -> CarteVideo(etat, v) }
        }
    }
}

@Composable
private fun CarteVideo(etat: Etat, v: Video) {
    Column(Modifier.clickable(remember { MutableInteractionSource() }, null) { etat.ouverte = v.id }) {
        Box(Modifier.fillMaxWidth().aspectRatio(9f / 13.5f).clip(RoundedCornerShape(18.dp)).border(1.dp, Trait, RoundedCornerShape(18.dp))) {
            Vignette(etat, v, Modifier.fillMaxSize())
            Text(
                duree(v.dureeMs), Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(RoundedCornerShape(9.dp)).background(Navy.copy(alpha = .82f)).padding(horizontal = 8.dp, vertical = 3.dp),
                fontSize = 13.sp, fontWeight = FontWeight.Bold,
            )
        }
        Text(v.titre, Modifier.padding(top = 9.dp, bottom = 2.dp), fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        v.publiee?.let { Text("Le ${jour(it)}", color = Gris, fontSize = 13.sp) }
    }
}

private fun motsCles(t: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    for (m in Regex("""#[\p{L}\p{N}_]+""").findAll(t)) {
        append(t.substring(i, m.range.first))
        withStyle(SpanStyle(color = Bleu)) { append(m.value) }
        i = m.range.last + 1
    }
    append(t.substring(i))
}

@Composable
fun EcranFiche(etat: Etat, v: Video, choisirZip: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var titre by remember { mutableStateOf<String?>(null) }
    var texte by remember { mutableStateOf<String?>(null) }
    var effacer by remember { mutableStateOf(false) }
    var copie by remember(v.id, v.description) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            BoutonIcone(R.drawable.ic_retour, "Retour") { etat.ouverte = null }
            BoutonIcone(R.drawable.ic_menu, "Renommer ou supprimer") { menu = true }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.width(146.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(18.dp)).border(1.dp, Trait, RoundedCornerShape(18.dp)).clickable(role = Role.Button, onClickLabel = "Lire la vidéo") { etat.lecture = v },
                    contentAlignment = Alignment.Center,
                ) {
                    Vignette(etat, v, Modifier.fillMaxSize())
                    Box(Modifier.size(58.dp).clip(CircleShape).background(Yellow), contentAlignment = Alignment.Center) { Ic(R.drawable.ic_lire, Navy, 30.dp, "Lire la vidéo") }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(v.titre, fontSize = 25.sp, lineHeight = 28.sp, fontWeight = FontWeight.Black)
                    Text("${duree(v.dureeMs)} · ${poids(v.octets)} · v${v.version}", color = Doux, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(v.publiee?.let { "Publiée le ${jour(it)}" } ?: "Ajoutée le ${jour(v.ajout)}", color = Gris, fontSize = 14.sp)
                }
            }
            Row(Modifier.fillMaxWidth().carte(16.dp).padding(4.dp)) {
                Moitie("À publier", v.publiee == null, Modifier.weight(1f)) { if (v.publiee != null) etat.modifier(v.id) { it.copy(publiee = null) } }
                Moitie("Publiée", v.publiee != null, Modifier.weight(1f)) { if (v.publiee == null) etat.modifier(v.id) { it.copy(publiee = System.currentTimeMillis()) } }
            }
            Column(Modifier.fillMaxWidth().carte().clickable { texte = v.description }.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)) {
                Text("Description", fontWeight = FontWeight.Black, fontSize = 15.sp)
                Spacer(Modifier.height(6.dp))
                if (v.description.isBlank()) Text("Touche ici pour l'écrire", Modifier.padding(bottom = 10.dp), color = Gris, fontSize = 15.sp)
                else {
                    Text(motsCles(v.description), color = Doux, fontSize = 15.sp, lineHeight = 21.sp)
                    Row(Modifier.height(48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { etat.copier(v); copie = true }, verticalAlignment = Alignment.CenterVertically) {
                        Ic(if (copie) R.drawable.ic_coche else R.drawable.ic_copier, if (copie) Vert else Yellow, 20.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(if (copie) "Description copiée" else "Copier la description", color = if (copie) Vert else Yellow, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().carte().clickable(role = Role.Button) { if (v.sources == null) choisirZip() else etat.partagerSources(v) }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ic(R.drawable.ic_dossier, Vert, 24.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Fichiers sources", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(if (v.sources == null) "Touche pour ajouter le fichier .zip" else "À renvoyer à Claude pour corriger la vidéo", color = Gris, fontSize = 14.sp)
                }
                val poidsZip = remember(v.sources) { v.sources?.let { java.io.File(etat.stock.dossier, it).length() } ?: 0 }
                if (poidsZip > 0) Text(poids(poidsZip), color = Doux, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                else if (v.sources == null) Ic(R.drawable.ic_plus, Yellow, 22.dp)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 14.dp, top = 4.dp).height(58.dp).clip(RoundedCornerShape(18.dp)).background(Yellow).clickable(role = Role.Button) { etat.versTikTok(v) },
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Ic(R.drawable.ic_envoi, Navy, 23.dp)
            Spacer(Modifier.width(10.dp))
            Text("Envoyer vers TikTok", color = Navy, fontWeight = FontWeight.Black, fontSize = 17.sp)
        }
    }

    if (menu) Feuille(v.titre, listOfNotNull(
        Choix("Renommer") { titre = v.titre },
        Choix("Modifier la description") { texte = v.description },
        if (v.sources != null) Choix("Changer les fichiers sources") { choisirZip() } else null,
        Choix("Supprimer la vidéo", danger = true) { effacer = true },
    )) { menu = false }
    titre?.let { t ->
        Fenetre("Renommer", { titre = null }, {
            Bouton("Annuler", plein = false) { titre = null }
            Bouton("Enregistrer", actif = t.isNotBlank()) { etat.modifier(v.id) { it.copy(titre = t.trim()) }; titre = null }
        }) { Champ(t, { titre = it }, "Titre") }
    }
    texte?.let { t ->
        Fenetre("Description", { texte = null }, {
            Bouton("Annuler", plein = false) { texte = null }
            Bouton("Enregistrer") { etat.modifier(v.id) { it.copy(description = t.trim()) }; texte = null }
        }) { Champ(t, { texte = it }, "Texte et hashtags", 5) }
    }
    if (effacer) Fenetre("Supprimer la vidéo ?", { effacer = false }, {
        Bouton("Annuler", plein = false) { effacer = false }
        Bouton("Supprimer", danger = true) { effacer = false; etat.supprimer(v) }
    }) { Text("« ${v.titre} » sera effacée du téléphone. Il n'y a pas d'autre copie dans l'appli.", color = Doux, fontSize = 15.sp, lineHeight = 21.sp) }
}

@Composable
private fun Moitie(texte: String, choisi: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.height(48.dp).clip(RoundedCornerShape(12.dp)).background(if (choisi) Yellow else Color.Transparent).clickable(role = Role.Tab, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(texte, color = if (choisi) Navy else Doux, fontWeight = if (choisi) FontWeight.Black else FontWeight.Bold, fontSize = 15.sp)
    }
}
