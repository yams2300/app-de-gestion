package bf.alex.argent.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import bf.alex.argent.data.EnveloppeAvecSolde

/**
 * Remplir une enveloppe depuis une autre, sans qu'aucun compte ne bouge.
 * C'est l'operation d'affectation, declenchee volontairement plutot que
 * subie comme consequence d'un depassement.
 */
@Composable
fun DeplacerEcran(
    vm: ArgentViewModel,
    enveloppeCibleId: Long,
    onRetour: () -> Unit,
    onTermine: () -> Unit
) {
    val enveloppes by vm.enveloppes.collectAsState()
    val cible = enveloppes.firstOrNull { it.enveloppe.id == enveloppeCibleId }

    var saisie by remember { mutableStateOf("") }
    var sources by remember { mutableStateOf<List<EnveloppeAvecSolde>>(emptyList()) }
    var choisie by remember { mutableStateOf<Long?>(null) }

    val montant = saisie.toLongOrNull() ?: 0L

    LaunchedEffect(enveloppeCibleId, montant) {
        vm.chargerSources(enveloppeCibleId, montant) { trouvees ->
            sources = trouvees
            if (choisie == null) choisie = trouvees.firstOrNull()?.enveloppe?.id
        }
    }

    val source = sources.firstOrNull { it.enveloppe.id == choisie }
    val possible = montant > 0 && source != null && source.solde >= montant

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        EnTete("Remplir ${cible?.enveloppe?.nom ?: ""}".trim(), onRetour = onRetour)
        Spacer(Modifier.height(16.dp))

        Text("MONTANT A DEPLACER", style = MaterialTheme.typography.labelSmall, color = Teintes.Attenue)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (saisie.isEmpty()) "0" else formaterFcfa(montant, avecUnite = false),
                style = MaterialTheme.typography.displaySmall,
                color = Teintes.Encre
            )
            Spacer(Modifier.width(8.dp))
            Text("F", style = MaterialTheme.typography.titleLarge, color = Teintes.Attenue)
        }

        Spacer(Modifier.height(20.dp))
        Text(
            "Prendre dans",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Teintes.Encre
        )
        Spacer(Modifier.height(10.dp))

        if (sources.isEmpty()) {
            Text(
                "Aucune autre enveloppe ne dispose d'argent.",
                style = MaterialTheme.typography.bodyMedium,
                color = Teintes.Attenue
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                sources.forEach { element ->
                    ChoixDeSource(
                        source = element,
                        manque = montant,
                        actif = element.enveloppe.id == choisie,
                        onChoix = { choisie = element.enveloppe.id }
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        PaveNumerique(
            onChiffre = { touche ->
                val candidat = (saisie + touche).trimStart('0')
                if (candidat.length <= 12) saisie = candidat
            },
            onEffacer = { saisie = saisie.dropLast(1) }
        )

        Spacer(Modifier.height(12.dp))
        BoutonPrincipal(texte = "Deplacer", actif = possible) {
            val depuis = choisie ?: return@BoutonPrincipal
            vm.deplacer(depuis, enveloppeCibleId, montant) { onTermine() }
        }
        Spacer(Modifier.height(20.dp))
    }
}
