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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EcranIdees(etat: Etat, edition: Idee?, editer: (Idee?) -> Unit) {
    var menu by remember { mutableStateOf<Idee?>(null) }
    val parEtat = etat.contenu.idees.groupBy { it.etat }
    val aFaire = parEtat[EtatIdee.A_FAIRE].orEmpty()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Titre("À faire", aFaire.size)
        if (aFaire.isEmpty()) Text("Plus d'idée en attente : touche le + pour en noter une.", color = Gris, fontSize = 15.sp)
        aFaire.forEach { i ->
            Row(Modifier.fillMaxWidth().carte().clickable { menu = i }, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(58.dp).clickable(role = Role.Checkbox) { etat.idee(i.copy(etat = EtatIdee.FAITE)) }.semantics { contentDescription = "Marquer comme faite : ${i.titre}" },
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.size(26.dp).border(2.dp, Yellow, RoundedCornerShape(9.dp))) }
                Column(Modifier.weight(1f).padding(top = 14.dp, bottom = 14.dp, end = 16.dp)) {
                    Text(i.titre, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (i.note.isNotBlank()) Text(i.note, color = Gris, fontSize = 14.sp)
                }
            }
        }
        Etiquettes("Faites", null, parEtat[EtatIdee.FAITE].orEmpty()) { menu = it }
        Etiquettes("Écartées", "Déjà trop vues sur TikTok", parEtat[EtatIdee.ECARTEE].orEmpty()) { menu = it }
    }

    menu?.let { i ->
        Feuille(i.titre, listOfNotNull(
            Choix("Modifier") { editer(i) },
            if (i.etat != EtatIdee.A_FAIRE) Choix("Remettre à faire") { etat.idee(i.copy(etat = EtatIdee.A_FAIRE)) } else null,
            if (i.etat != EtatIdee.ECARTEE) Choix("Écarter ce sujet") { etat.idee(i.copy(etat = EtatIdee.ECARTEE)) } else null,
            Choix("Supprimer", danger = true) { etat.effacer(i) },
        )) { menu = null }
    }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Etiquettes(titre: String, sous: String?, liste: List<Idee>, toucher: (Idee) -> Unit) {
    if (liste.isEmpty()) return
    Spacer(Modifier.height(4.dp))
    Titre(titre, liste.size)
    if (sous != null) Text(sous, color = Gris, fontSize = 14.sp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        liste.forEach { i ->
            Box(Modifier.height(44.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, Trait, RoundedCornerShape(12.dp)).clickable { toucher(i) }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                Text(i.titre, color = Gris, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}
