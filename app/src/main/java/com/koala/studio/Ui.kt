package com.koala.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun Ic(id: Int, tint: Color = Color.White, taille: Dp = 22.dp, desc: String? = null) =
    Icon(painterResource(id), desc, Modifier.size(taille), tint = tint)

fun Modifier.carte(r: Dp = 18.dp) = clip(RoundedCornerShape(r)).background(Carte).border(1.dp, Trait, RoundedCornerShape(r))

@Composable
fun BoutonIcone(id: Int, desc: String, fond: Color = Color.Transparent, tint: Color = Color.White, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(fond).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Ic(id, tint, 25.dp, desc)
    }
}

@Composable
fun Bouton(texte: String, modifier: Modifier = Modifier, plein: Boolean = true, danger: Boolean = false, actif: Boolean = true, onClick: () -> Unit) {
    val fond = when { !plein -> Color.Transparent; danger -> Rouge; else -> Yellow }
    val encre = when { plein -> Navy; danger -> Rouge; else -> Doux }
    Box(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).background(if (actif) fond else fond.copy(alpha = .35f))
            .clickable(enabled = actif, role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texte, color = encre, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
}

@Composable
fun Titre(texte: String, nombre: Int) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(texte, fontSize = 18.sp, fontWeight = FontWeight.Black, modifier = Modifier.alignByBaseline())
        Spacer(Modifier.width(8.dp))
        Text("$nombre", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Gris, modifier = Modifier.alignByBaseline())
    }
}

@Composable
fun Fenetre(titre: String, fermer: () -> Unit, boutons: @Composable () -> Unit, contenu: @Composable ColumnScope.() -> Unit) {
    Dialog(fermer, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(18.dp).fillMaxWidth().carte(24.dp).padding(20.dp)) {
            Text(titre, fontWeight = FontWeight.Black, fontSize = 20.sp)
            Spacer(Modifier.height(14.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = contenu)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) { boutons() }
        }
    }
}

@Composable
fun Champ(valeur: String, changer: (String) -> Unit, label: String, lignes: Int = 1) {
    OutlinedTextField(
        value = valeur, onValueChange = changer, modifier = Modifier.fillMaxWidth(), singleLine = lignes == 1,
        minLines = lignes, maxLines = if (lignes == 1) 1 else 12, label = { Text(label) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Yellow, unfocusedBorderColor = Trait, focusedLabelColor = Yellow, unfocusedLabelColor = Gris,
            cursorColor = Yellow, focusedTextColor = Color.White, unfocusedTextColor = Color.White,
        ),
    )
}

data class Choix(val label: String, val danger: Boolean = false, val onClick: () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Feuille(titre: String, choix: List<Choix>, fermer: () -> Unit) {
    ModalBottomSheet(fermer, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Carte, contentColor = Color.White) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            Text(titre, Modifier.padding(horizontal = 24.dp, vertical = 6.dp), color = Gris, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            choix.forEach { c ->
                Text(
                    c.label, Modifier.fillMaxWidth().clickable { fermer(); c.onClick() }.padding(horizontal = 24.dp, vertical = 15.dp),
                    color = if (c.danger) Rouge else Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun Occupe(texte: String, avance: Float?) {
    Dialog({}, DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Column(Modifier.carte(22.dp).padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (avance == null) CircularProgressIndicator(color = Yellow)
            else {
                Text("${(avance * 100).toInt()} %", color = Yellow, fontWeight = FontWeight.Black, fontSize = 26.sp)
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(progress = { avance }, modifier = Modifier.width(200.dp), color = Yellow, trackColor = Trait)
            }
            Spacer(Modifier.height(16.dp))
            Text(texte, color = Doux, fontWeight = FontWeight.Bold)
        }
    }
}
