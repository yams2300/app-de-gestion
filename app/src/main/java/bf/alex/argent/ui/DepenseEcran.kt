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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import bf.alex.argent.data.ResultatDepense

/**
 * La saisie tient en deux gestes, parce que l'enveloppe est deja connue :
 * le montant au pave, puis la validation. Le solde restant est affiche
 * au-dessus du pave, donc le depassement est annonce pendant la frappe
 * et non decouvert apres.
 */
@Composable
fun DepenseEcran(
    vm: ArgentViewModel,
    enveloppeId: Long,
    onRetour: () -> Unit,
    onChanger: () -> Unit,
    onArbitrage: (enveloppeId: Long, compteId: Long, montant: Long, manque: Long) -> Unit,
    onTermine: () -> Unit
) {
    val enveloppes by vm.enveloppes.collectAsState()
    val comptes by vm.comptes.collectAsState()
    val element = enveloppes.firstOrNull { it.enveloppe.id == enveloppeId }

    var saisie by remember { mutableStateOf("") }
    var compteId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(comptes) {
        if (compteId == null) compteId = comptes.firstOrNull()?.compte?.id
    }

    val montant = saisie.toLongOrNull() ?: 0L
    val solde = element?.solde ?: 0L
    val depassement = montant > solde
    val manque = (montant - solde).coerceAtLeast(0L)

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 20.dp)) {
        EnTete("Depense", onRetour = onRetour)
        Spacer(Modifier.height(16.dp))

        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Teintes.Surface),
            border = BorderStroke(1.dp, Teintes.Ligne),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        element?.enveloppe?.nom ?: "Enveloppe",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Teintes.Encre
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "il reste ${formaterFcfa(solde)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (solde <= 0) Teintes.Rouge else Teintes.Attenue
                    )
                }
                TextButton(onClick = onChanger) {
                    Text(
                        "changer",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Teintes.Ocre
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        SelecteurDeCompte(
            comptes = comptes.map { it.compte.id to it.compte.nom },
            selectionne = compteId,
            onSelection = { compteId = it }
        )

        Spacer(Modifier.height(26.dp))
        Text("MONTANT", style = MaterialTheme.typography.labelSmall, color = Teintes.Attenue)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (saisie.isEmpty()) "0" else formaterFcfa(montant, avecUnite = false),
                style = MaterialTheme.typography.displaySmall,
                color = if (depassement) Teintes.Rouge else Teintes.Encre
            )
            Spacer(Modifier.width(8.dp))
            Text("F", style = MaterialTheme.typography.titleLarge, color = Teintes.Attenue)
        }

        if (depassement) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Depasse l'enveloppe de ${formaterFcfa(manque)} — un arbitrage sera demande",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = Teintes.Rouge
            )
        }

        Spacer(Modifier.weight(1f))

        PaveNumerique(
            onChiffre = { touche ->
                val candidat = (saisie + touche).trimStart('0')
                if (candidat.length <= 12) saisie = candidat
            },
            onEffacer = { saisie = saisie.dropLast(1) }
        )

        Spacer(Modifier.height(12.dp))
        BoutonPrincipal(
            texte = "Valider",
            actif = montant > 0 && compteId != null
        ) {
            val compte = compteId ?: return@BoutonPrincipal
            vm.noterDepense(enveloppeId, compte, montant) { resultat ->
                when (resultat) {
                    is ResultatDepense.Enregistree -> onTermine()
                    is ResultatDepense.ArbitrageRequis ->
                        onArbitrage(enveloppeId, compte, montant, resultat.manque)
                    is ResultatDepense.Invalide -> Unit
                }
            }
        }
    }
}

@Composable
private fun SelecteurDeCompte(
    comptes: List<Pair<Long, String>>,
    selectionne: Long?,
    onSelection: (Long) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        comptes.forEach { (id, nom) ->
            val actif = id == selectionne
            Card(
                onClick = { onSelection(id) },
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(9.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (actif) Teintes.Surface else Teintes.Piste
                ),
                border = BorderStroke(1.dp, if (actif) Teintes.LigneForte else Teintes.Piste),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        nom,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (actif) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (actif) Teintes.Encre else Teintes.Attenue
                    )
                }
            }
        }
    }
}
