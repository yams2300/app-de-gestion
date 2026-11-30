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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
 * Regle 2 : une enveloppe vide ne bloque pas, elle demande un arbitrage.
 * L'ecran annonce le depassement, demande ou prendre la difference, et
 * affiche pour chaque option ce qu'il restera apres. C'est cet affichage
 * de la consequence qui transforme la contrainte en apprentissage.
 */
@Composable
fun ArbitrageEcran(
    vm: ArgentViewModel,
    enveloppeId: Long,
    compteId: Long,
    montant: Long,
    manque: Long,
    onRetour: () -> Unit,
    onTermine: () -> Unit
) {
    val enveloppes by vm.enveloppes.collectAsState()
    val cible = enveloppes.firstOrNull { it.enveloppe.id == enveloppeId }

    var sources by remember { mutableStateOf<List<EnveloppeAvecSolde>>(emptyList()) }
    var choisie by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(enveloppeId, manque) {
        vm.chargerSources(enveloppeId, manque) { trouvees ->
            sources = trouvees
            choisie = trouvees.firstOrNull { it.solde >= manque }?.enveloppe?.id
                ?: trouvees.firstOrNull()?.enveloppe?.id
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        EnTete("Arbitrage", onRetour = onRetour)
        Spacer(Modifier.height(16.dp))

        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Teintes.RougeVoile),
            border = BorderStroke(1.dp, Teintes.RougeLigne),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "${cible?.enveloppe?.nom ?: "Cette enveloppe"} est a sec",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Teintes.Rouge
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Cette depense de ${formaterFcfa(montant)} depasse l'enveloppe de " +
                        "${formaterFcfa(manque)}. Elle sera enregistree quand meme — " +
                        "il faut seulement dire ou prendre la difference.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Teintes.Encre
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Ou prendre les ${formaterFcfa(manque)} ?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Teintes.Encre
        )
        Spacer(Modifier.height(10.dp))

        if (sources.isEmpty()) {
            Text(
                "Aucune autre enveloppe ne dispose d'argent. Tu peux enregistrer " +
                    "la depense malgre tout : l'enveloppe passera en negatif, ce qui " +
                    "est la verite puisque l'argent est bien parti du compte.",
                style = MaterialTheme.typography.bodyMedium,
                color = Teintes.Attenue
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                sources.forEach { source ->
                    ChoixDeSource(
                        source = source,
                        manque = manque,
                        actif = source.enveloppe.id == choisie,
                        onChoix = { choisie = source.enveloppe.id }
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Teintes.Surface),
            border = BorderStroke(1.dp, Teintes.Ligne),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Text(
                "L'epargne objectif n'apparait pas dans cette liste : elle n'est " +
                    "jamais proposee comme source d'arbitrage.",
                style = MaterialTheme.typography.bodySmall,
                color = Teintes.Attenue,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        if (sources.isNotEmpty()) {
            BoutonPrincipal(
                texte = "Deplacer ${formaterFcfa(manque)} et valider",
                actif = choisie != null
            ) {
                vm.conclureAvecArbitrage(enveloppeId, compteId, montant, manque, choisie) {
                    onTermine()
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        BoutonSecondaire(
            texte = "Enregistrer sans arbitrage (enveloppe en negatif)",
            couleur = Teintes.Rouge
        ) {
            vm.conclureAvecArbitrage(enveloppeId, compteId, montant, manque, null) {
                onTermine()
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun ChoixDeSource(
    source: EnveloppeAvecSolde,
    manque: Long,
    actif: Boolean,
    onChoix: () -> Unit
) {
    val suffit = source.solde >= manque
    val apres = source.solde - manque

    Card(
        onClick = onChoix,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (actif) Teintes.OcreVoile else Teintes.Surface
        ),
        border = BorderStroke(
            if (actif) 2.dp else 1.dp,
            if (actif) Teintes.Ocre else Teintes.LigneForte
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = actif,
                onClick = onChoix,
                colors = RadioButtonDefaults.colors(selectedColor = Teintes.Ocre)
            )
            Spacer(Modifier.height(0.dp))
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text(
                    source.enveloppe.nom,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (actif) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (actif) Teintes.OcreSombre else Teintes.Encre
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    if (suffit)
                        "${formaterFcfa(source.solde)} disponibles — il restera ${formaterFcfa(apres)}"
                    else
                        "${formaterFcfa(source.solde)} disponibles — ne suffit pas",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (suffit) Teintes.Attenue else Teintes.Rouge
                )
            }
        }
    }
}
