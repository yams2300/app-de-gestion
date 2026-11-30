package bf.alex.argent.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import bf.alex.argent.data.Famille

/**
 * Les operations possibles sur une enveloppe. C'est cet ecran qui donne un
 * domicile aux actions que la navigation par l'action n'hebergeait pas :
 * remplir l'enveloppe depuis une autre, consulter son historique,
 * changer son plafond.
 */
@Composable
fun DetailEnveloppeEcran(
    vm: ArgentViewModel,
    enveloppeId: Long,
    onRetour: () -> Unit,
    onDepense: () -> Unit,
    onRemplir: () -> Unit,
    onHistorique: () -> Unit,
    onReglage: () -> Unit
) {
    val enveloppes by vm.enveloppes.collectAsState()
    val element = enveloppes.firstOrNull { it.enveloppe.id == enveloppeId }

    if (element == null) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            EnTete("Enveloppe", onRetour = onRetour)
            Spacer(Modifier.height(16.dp))
            Text("Enveloppe introuvable.", color = Teintes.Attenue)
        }
        return
    }

    val enveloppe = element.enveloppe
    val estNegative = element.solde < 0
    val alerte = estNegative || (element.estPlafonnee && element.partDuPlafond <= 0.1f)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        EnTete(enveloppe.nom, onRetour = onRetour)
        Spacer(Modifier.height(16.dp))

        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Teintes.Surface),
            border = BorderStroke(1.dp, if (alerte) Teintes.RougeLigne else Teintes.Ligne),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    if (estNegative) "IL MANQUE" else "IL RESTE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Teintes.Attenue
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    formaterFcfa(element.solde),
                    style = MaterialTheme.typography.displaySmall,
                    color = if (alerte) Teintes.Rouge else Teintes.Encre
                )
                if (element.estPlafonnee) {
                    Spacer(Modifier.height(12.dp))
                    BarreDePlafond(
                        part = element.partDuPlafond,
                        couleur = if (alerte) Teintes.Rouge else Teintes.Ocre
                    )
                    Spacer(Modifier.height(9.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Depense ce mois ${formaterFcfa(element.depenseDuMois)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Teintes.Attenue
                        )
                        Text(
                            "Plafond ${formaterFcfa(enveloppe.plafond)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Teintes.Attenue
                        )
                    }
                } else {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Depense ce mois ${formaterFcfa(element.depenseDuMois)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Teintes.Attenue
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Text(
            "Que veux-tu faire ?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Teintes.Encre
        )
        Spacer(Modifier.height(10.dp))

        if (enveloppe.famille != Famille.RELIQUAT) {
            BoutonPrincipal("Noter une depense", onClick = onDepense)
            Spacer(Modifier.height(10.dp))
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LigneAction(
                titre = "Remplir depuis une autre enveloppe",
                sousTitre = "Deplacement interne, les comptes ne bougent pas",
                onClick = onRemplir
            )
            LigneAction(
                titre = "Voir les operations",
                sousTitre = "Tout l'historique de cette enveloppe",
                onClick = onHistorique
            )
            if (enveloppe.famille != Famille.RELIQUAT) {
                LigneAction(
                    titre = if (enveloppe.famille == Famille.QUOTIDIENNE) "Modifier le plafond"
                    else "Modifier la regle d'alimentation",
                    sousTitre = when (enveloppe.famille) {
                        Famille.QUOTIDIENNE ->
                            if (enveloppe.plafond > 0) "${formaterFcfa(enveloppe.plafond)} par mois"
                            else "Aucun plafond defini"
                        else -> decrireRegle(enveloppe.regleAlimentation, enveloppe.valeurRegle)
                    },
                    onClick = onReglage
                )
            }
        }

        if (enveloppe.famille == Famille.RELIQUAT) {
            Spacer(Modifier.height(16.dp))
            Text(
                "Non affecte existe toujours et ne se supprime pas : c'est la que " +
                    "tombe ce qui n'a ete donne a personne.",
                style = MaterialTheme.typography.bodySmall,
                color = Teintes.Attenue
            )
        }

        Spacer(Modifier.height(20.dp))
    }
}
