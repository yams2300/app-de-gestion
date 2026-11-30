package bf.alex.argent.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import bf.alex.argent.data.OperationAffichee
import bf.alex.argent.data.TypeOperation
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoriqueEcran(
    vm: ArgentViewModel,
    enveloppeId: Long,
    onRetour: () -> Unit
) {
    val flux = remember(enveloppeId) { vm.operationsDe(enveloppeId) }
    val operations by flux.collectAsState(initial = emptyList())
    val enveloppe = vm.enveloppe(enveloppeId)?.enveloppe

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 20.dp)) {
        EnTete(enveloppe?.nom ?: "Operations", onRetour = onRetour)
        Spacer(Modifier.height(8.dp))

        if (operations.isEmpty()) {
            Text(
                "Aucune operation sur cette enveloppe pour l'instant.",
                style = MaterialTheme.typography.bodyMedium,
                color = Teintes.Attenue,
                modifier = Modifier.padding(top = 12.dp)
            )
            return@Column
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            items(operations) { ligne ->
                LigneOperation(ligne, enveloppeId)
                HorizontalDivider(color = Teintes.Ligne)
            }
        }
    }
}

private val formatDate: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)

@Composable
private fun LigneOperation(ligne: OperationAffichee, enveloppeId: Long) {
    val operation = ligne.operation
    val entrant = operation.enveloppeDestId == enveloppeId
    val signe = if (entrant) "+" else "-"
    val couleur = if (entrant) Teintes.Vert else Teintes.Encre

    val libelle = when (operation.type) {
        TypeOperation.DEPENSE -> operation.libelle ?: "Depense"
        TypeOperation.RENTREE -> "Rentree"
        TypeOperation.TRANSFERT -> "Transfert entre comptes"
        TypeOperation.AFFECTATION ->
            if (entrant) "Recu de ${ligne.nomEnveloppeSource ?: "une enveloppe"}"
            else "Donne a ${ligne.nomEnveloppeDest ?: "une enveloppe"}"
    }

    val date = Instant.ofEpochMilli(operation.date)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(formatDate)

    Row(
        Modifier.fillMaxWidth().padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                libelle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Teintes.Encre
            )
            Spacer(Modifier.height(2.dp))
            Text(
                buildString {
                    append(date)
                    val compte = ligne.nomCompteSource ?: ligne.nomCompteDest
                    if (compte != null) {
                        append(" · ")
                        append(compte)
                    }
                    if (operation.aClasser) append(" · a classer")
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (operation.aClasser) Teintes.Ocre else Teintes.Attenue
            )
        }
        Text(
            "$signe${formaterFcfa(operation.montant)}",
            style = MaterialTheme.typography.titleMedium,
            color = couleur
        )
    }
}
