package com.koala.studio

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun Idee.sousTitre() = if (accroche.isNotBlank()) "« $accroche »" else note

@Composable
fun EcranIdees(etat: Etat, edition: Idee?, editer: (Idee?) -> Unit) {
    val parEtat = etat.contenu.idees.groupBy { it.etat }
    val proposees = parEtat[EtatIdee.PROPOSEE].orEmpty()
    val aMonter = parEtat[EtatIdee.A_FAIRE].orEmpty()
    val ouvrir = { i: Idee -> etat.ideeOuverte = i.id }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (proposees.isNotEmpty()) {
            Titre("Proposées par Claude", proposees.size)
            proposees.forEach { i ->
                Column(Modifier.fillMaxWidth().carte().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { ouvrir(i) }) {
                        Text(i.titre, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        if (i.sousTitre().isNotBlank()) Text(i.sousTitre(), color = Gris, fontSize = 14.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Bouton("Garder", Modifier.weight(1f)) { etat.idee(i.copy(etat = EtatIdee.A_FAIRE)) }
                        Bouton("Écarter", Modifier.weight(1f).border(1.dp, Trait, RoundedCornerShape(16.dp)), plein = false) { etat.idee(i.copy(etat = EtatIdee.ECARTEE)) }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Titre("À monter", aMonter.size)
        if (aMonter.isEmpty()) Text("Garde une idée proposée, ou touche le + pour en noter une.", color = Gris, fontSize = 15.sp)
        aMonter.forEach { i ->
            Row(Modifier.fillMaxWidth().carte().clickable { ouvrir(i) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(i.titre, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (i.sousTitre().isNotBlank()) Text(i.sousTitre(), color = Gris, fontSize = 14.sp)
                }
                Spacer(Modifier.width(10.dp))
                Ic(R.drawable.ic_suite, Gris, 20.dp)
            }
        }
        Etiquettes("Faites", null, parEtat[EtatIdee.FAITE].orEmpty(), ouvrir)
        Etiquettes("Écartées", "Sujets mis de côté", parEtat[EtatIdee.ECARTEE].orEmpty(), ouvrir)
    }
    if (etat.ideeOuverte == null) EditionIdee(etat, edition, editer)
}

@Composable
fun EditionIdee(etat: Etat, edition: Idee?, editer: (Idee?) -> Unit) {
    edition?.let { i ->
        Fenetre(if (etat.contenu.idees.any { it.id == i.id }) "Modifier l'idée" else "Nouvelle idée", { editer(null) }, {
            Bouton("Annuler", plein = false) { editer(null) }
            Bouton("Enregistrer", actif = i.titre.isNotBlank()) { etat.idee(i.copy(titre = i.titre.trim(), note = i.note.trim())); editer(null) }
        }) {
            Champ(i.titre, { editer(i.copy(titre = it)) }, "Sujet")
            Spacer(Modifier.height(10.dp))
            Champ(i.note, { editer(i.copy(note = it)) }, "Note (facultatif)", 2)
        }
    }
}

@Composable
fun FicheIdee(etat: Etat, i: Idee, editer: (Idee?) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BoutonIcone(R.drawable.ic_retour, "Retour aux idées") { etat.ideeOuverte = null }
            Text(
                when (i.etat) { EtatIdee.PROPOSEE -> "Proposée par Claude"; EtatIdee.A_FAIRE -> "À monter"; EtatIdee.FAITE -> "Faite"; EtatIdee.ECARTEE -> "Écartée" },
                Modifier.weight(1f), color = Gris, fontWeight = FontWeight.Bold, fontSize = 14.sp,
            )
            BoutonIcone(R.drawable.ic_menu, "Plus d'options") { menu = true }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text(i.titre, Modifier.semantics { heading() }, fontSize = 26.sp, fontWeight = FontWeight.Black, lineHeight = 30.sp, letterSpacing = (-.4).sp)
            if (i.accroche.isNotBlank())
                Text("« ${i.accroche} »", Modifier.fillMaxWidth().carte(16.dp).padding(horizontal = 16.dp, vertical = 14.dp), fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 23.sp)
            Rubrique("À l'image", i.image)
            Rubrique("Pourquoi ça accroche", i.pourquoi)
            Rubrique("Note", i.note)
            if (i.verifier.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Etiquette("À vérifier")
                i.verifier.forEach { v ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(top = 2.dp).size(18.dp).border(2.dp, Gris, RoundedCornerShape(6.dp)))
                        Spacer(Modifier.width(10.dp))
                        Text(v, color = Doux, fontSize = 15.sp, lineHeight = 21.sp)
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (i.etat == EtatIdee.PROPOSEE || i.etat == EtatIdee.A_FAIRE) Bouton("Monter celle-ci", Modifier.fillMaxWidth()) { etat.monter(i) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val bord = Modifier.weight(1f).border(1.dp, Trait, RoundedCornerShape(16.dp))
                when (i.etat) {
                    EtatIdee.PROPOSEE -> {
                        Bouton("Garder", bord, plein = false) { etat.idee(i.copy(etat = EtatIdee.A_FAIRE)) }
                        Bouton("Écarter", bord, plein = false) { etat.idee(i.copy(etat = EtatIdee.ECARTEE)); etat.ideeOuverte = null }
                    }
                    EtatIdee.A_FAIRE -> {
                        Bouton("Marquer faite", bord, plein = false) { etat.idee(i.copy(etat = EtatIdee.FAITE)) }
                        Bouton("Écarter", bord, plein = false) { etat.idee(i.copy(etat = EtatIdee.ECARTEE)); etat.ideeOuverte = null }
                    }
                    else -> Bouton("Remettre à monter", bord, plein = false) { etat.idee(i.copy(etat = EtatIdee.A_FAIRE)) }
                }
            }
            if (i.etat == EtatIdee.PROPOSEE || i.etat == EtatIdee.A_FAIRE)
                Text("« Monter celle-ci » copie le message à coller dans Claude", Modifier.fillMaxWidth(), color = Gris, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
    if (menu) Feuille(i.titre, listOf(
        Choix("Modifier") { editer(i) },
        Choix("Supprimer", danger = true) { etat.effacer(i) },
    )) { menu = false }
}

@Composable
private fun Etiquette(t: String) = Text(t.uppercase(), color = Yellow, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)

@Composable
private fun Rubrique(titre: String, texte: String) {
    if (texte.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Etiquette(titre)
        Text(texte, color = Doux, fontSize = 15.sp, lineHeight = 21.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Etiquettes(titre: String, sous: String?, liste: List<Idee>, toucher: (Idee) -> Unit) {
    if (liste.isEmpty()) return
    Spacer(Modifier.height(4.dp))
    Titre(titre, liste.size)
    if (sous != null) Text(sous, color = Gris, fontSize = 14.sp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        liste.forEach { i ->
            Box(Modifier.height(44.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, Trait, RoundedCornerShape(12.dp)).clickable(role = Role.Button) { toucher(i) }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                Text(i.titre, color = Gris, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}
