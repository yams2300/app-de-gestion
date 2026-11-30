package bf.alex.argent.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bf.alex.argent.data.EnveloppeAvecSolde
import bf.alex.argent.data.Famille

@Composable
fun EnTete(titre: String, onRetour: (() -> Unit)? = null, actionFin: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onRetour != null) {
            IconButton(
                onClick = onRetour,
                modifier = Modifier
                    .size(36.dp)
                    .background(Teintes.Surface, RoundedCornerShape(10.dp))
            ) {
                Text("‹", fontSize = MaterialTheme.typography.titleLarge.fontSize, color = Teintes.Encre)
            }
            Spacer(Modifier.width(12.dp))
        }
        Text(titre, style = MaterialTheme.typography.headlineSmall, color = Teintes.Encre)
        Spacer(Modifier.weight(1f))
        actionFin?.invoke()
    }
}

@Composable
fun TitreSection(texte: String, couleur: Color = Teintes.Attenue, suffixe: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            texte.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = couleur
        )
        if (suffixe != null) {
            Spacer(Modifier.weight(1f))
            Text(suffixe, style = MaterialTheme.typography.labelSmall, color = Teintes.Ocre)
        }
    }
}

/** La barre de plafond. Elle montre ce qui reste, pas ce qui a ete depense. */
@Composable
fun BarreDePlafond(part: Float, couleur: Color, fond: Color = Teintes.Piste) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .background(fond, RoundedCornerShape(3.dp))
    ) {
        if (part > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(part)
                    .height(6.dp)
                    .background(couleur, RoundedCornerShape(3.dp))
            )
        }
    }
}

/**
 * Un bloc d'enveloppe. La taille dit l'importance : les quotidiennes
 * occupent toute la largeur, les reservees sont plus discretes.
 */
@Composable
fun BlocEnveloppe(
    element: EnveloppeAvecSolde,
    onClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val enveloppe = element.enveloppe
    val estEpuisee = element.estPlafonnee && element.partDuPlafond <= 0.1f
    val estNegative = element.solde < 0
    val alerte = estNegative || estEpuisee

    val fond = when {
        enveloppe.famille == Famille.RESERVEE && enveloppe.ordre == 0 -> Teintes.VertVoile
        else -> Teintes.Surface
    }
    val bordure = when {
        alerte -> Teintes.RougeLigne
        enveloppe.famille == Famille.RESERVEE && enveloppe.ordre == 0 -> Teintes.VertLigne
        else -> Teintes.Ligne
    }
    val couleurMontant = when {
        alerte -> Teintes.Rouge
        enveloppe.famille == Famille.RESERVEE && enveloppe.ordre == 0 -> Teintes.VertSombre
        else -> Teintes.Encre
    }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = fond),
        border = BorderStroke(1.dp, bordure),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 11.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    enveloppe.nom,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = couleurMontant.takeIf { compact } ?: Teintes.Encre,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    formaterFcfa(element.solde),
                    style = MaterialTheme.typography.titleLarge,
                    color = couleurMontant
                )
            }
            if (!compact && element.estPlafonnee) {
                Spacer(Modifier.height(9.dp))
                BarreDePlafond(
                    part = element.partDuPlafond,
                    couleur = if (alerte) Teintes.Rouge else Teintes.Ocre
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${formaterPourcent(element.partDuPlafond)} du plafond de ${formaterFcfa(enveloppe.plafond)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (alerte) Teintes.Rouge else Teintes.Attenue
                )
            } else if (!compact && !element.estPlafonnee && enveloppe.famille == Famille.QUOTIDIENNE) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Plafond a definir",
                    style = MaterialTheme.typography.bodySmall,
                    color = Teintes.Ocre
                )
            }
        }
    }
}

@Composable
fun LigneAction(
    titre: String,
    sousTitre: String? = null,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Teintes.Surface),
        border = BorderStroke(1.dp, Teintes.Ligne),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    titre,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Teintes.Encre
                )
                if (sousTitre != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(sousTitre, style = MaterialTheme.typography.bodySmall, color = Teintes.Attenue)
                }
            }
            Text("›", style = MaterialTheme.typography.titleMedium, color = Teintes.Attenue)
        }
    }
}

@Composable
fun BoutonPrincipal(texte: String, actif: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = actif,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Teintes.Ocre,
            contentColor = Color.White,
            disabledContainerColor = Teintes.LigneForte,
            disabledContentColor = Color.White
        )
    ) {
        Text(texte, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun BoutonSecondaire(texte: String, couleur: Color = Teintes.Encre, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Teintes.LigneForte),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = couleur)
    ) {
        Text(texte, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Le pave numerique. Il est toujours visible : la saisie doit tenir en
 * deux gestes, sans champ a selectionner ni clavier a faire apparaitre.
 */
@Composable
fun PaveNumerique(
    onChiffre: (String) -> Unit,
    onEffacer: () -> Unit
) {
    val touches = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("000", "0", "⌫")
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        touches.forEach { rangee ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rangee.forEach { touche ->
                    OutlinedButton(
                        onClick = { if (touche == "⌫") onEffacer() else onChiffre(touche) },
                        modifier = Modifier.weight(1f).height(58.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Teintes.Ligne),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Teintes.Surface,
                            contentColor = if (touche == "000" || touche == "⌫") Teintes.Attenue else Teintes.Encre
                        )
                    ) {
                        Text(
                            touche,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
