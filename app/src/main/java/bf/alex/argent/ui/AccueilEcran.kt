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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import bf.alex.argent.data.Famille
import java.time.LocalDate
import java.time.format.TextStyle as StyleDeTexte
import java.util.Locale

/**
 * L'ecran d'accueil repond a une seule question : est-ce que je peux
 * depenser maintenant. Chaque enveloppe est un bloc, et ouvrir un bloc
 * mene aux operations possibles sur cette enveloppe.
 */
@Composable
fun AccueilEcran(
    vm: ArgentViewModel,
    onEnveloppe: (Long) -> Unit,
    onRentree: () -> Unit,
    onReglage: () -> Unit,
    onAClasser: () -> Unit
) {
    val enveloppes by vm.enveloppes.collectAsState()
    val comptes by vm.comptes.collectAsState()
    val objectif by vm.objectif.collectAsState()
    val aClasser by vm.nombreAClasser.collectAsState()

    val quotidiennes = enveloppes.filter { it.enveloppe.famille == Famille.QUOTIDIENNE }
    val reservees = enveloppes.filter { it.enveloppe.famille == Famille.RESERVEE }
    val reliquat = enveloppes.firstOrNull { it.enveloppe.famille == Famille.RELIQUAT }
    val idEpargne = objectif?.enveloppeId
    val epargne = reservees.firstOrNull { it.enveloppe.id == idEpargne }
    val autresReservees = reservees.filter { it.enveloppe.id != idEpargne }

    val mois = LocalDate.now()
        .month
        .getDisplayName(StyleDeTexte.FULL_STANDALONE, Locale.FRENCH)
        .replaceFirstChar { it.titlecase(Locale.FRENCH) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                mois.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Teintes.Attenue
            )
            Spacer(Modifier.weight(1f))
            if (reliquat != null) {
                Text(
                    "Non affecte · ${formaterFcfa(reliquat.solde)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Teintes.Ocre
                )
            }
            TextButton(onClick = onReglage) {
                Text("Reglage", style = MaterialTheme.typography.bodySmall, color = Teintes.Attenue)
            }
        }

        Text(
            "Mes enveloppes",
            style = MaterialTheme.typography.headlineMedium,
            color = Teintes.Encre,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
        )

        if (aClasser > 0) {
            Card(
                onClick = onAClasser,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Teintes.AmbreVoile),
                border = BorderStroke(1.dp, Teintes.AmbreLigne),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Text(
                    if (aClasser == 1) "1 depense a classer" else "$aClasser depenses a classer",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Teintes.AmbreEncre,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }

        if (quotidiennes.isNotEmpty()) {
            TitreSection("A surveiller", suffixe = "${quotidiennes.size} sur 3")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quotidiennes.forEach { element ->
                    BlocEnveloppe(element = element, onClick = { onEnveloppe(element.enveloppe.id) })
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        if (reservees.isNotEmpty()) {
            TitreSection("Reserve")
            Spacer(Modifier.height(8.dp))
            if (epargne != null) {
                BlocEnveloppe(element = epargne, onClick = { onEnveloppe(epargne.enveloppe.id) })
                Spacer(Modifier.height(8.dp))
            }
            autresReservees.chunked(2).forEach { paire ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    paire.forEach { element ->
                        BlocEnveloppe(
                            element = element,
                            onClick = { onEnveloppe(element.enveloppe.id) },
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (paire.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(10.dp))
        }

        if (comptes.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                comptes.forEach { element ->
                    Text(
                        "${element.compte.nom} ${formaterFcfa(element.solde)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Teintes.Attenue
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        BoutonSecondaire("J'ai recu de l'argent", onClick = onRentree)
        Spacer(Modifier.height(8.dp))
    }
}
