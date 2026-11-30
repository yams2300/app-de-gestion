package bf.alex.argent.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Regle 4 : aucune operation n'est perdue faute de classement. Une depense
 * dont l'enveloppe etait incertaine a ete imputee au reliquat ; elle se
 * range ici, et le solde des comptes est reste exact entre-temps.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AClasserEcran(
    vm: ArgentViewModel,
    onRetour: () -> Unit
) {
    val operations by vm.fluxAClasserEtat.collectAsState()
    val enveloppes by vm.enveloppes.collectAsState()

    val candidates = enveloppes.filter { it.enveloppe.famille != Famille.RELIQUAT }
    val format = DateTimeFormatter.ofPattern("d MMMM", Locale.FRENCH)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        EnTete("A classer", onRetour = onRetour)
        Spacer(Modifier.height(12.dp))

        if (operations.isEmpty()) {
            Text(
                "Tout est classe. Les depenses enregistrees sans enveloppe " +
                    "apparaissent ici jusqu'a ce que tu leur en donnes une.",
                style = MaterialTheme.typography.bodyMedium,
                color = Teintes.Attenue
            )
            return@Column
        }

        Text(
            "Ces depenses ont ete imputees a Non affecte pour ne pas bloquer la " +
                "saisie. Choisis leur enveloppe.",
            style = MaterialTheme.typography.bodySmall,
            color = Teintes.Attenue
        )
        Spacer(Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            operations.forEach { operation ->
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Teintes.Surface),
                    border = BorderStroke(1.dp, Teintes.Ligne),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                operation.libelle ?: "Depense",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Teintes.Encre,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                formaterFcfa(operation.montant),
                                style = MaterialTheme.typography.titleLarge,
                                color = Teintes.Encre
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            Instant.ofEpochMilli(operation.date)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                                .format(format),
                            style = MaterialTheme.typography.bodySmall,
                            color = Teintes.Attenue
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            candidates.forEach { element ->
                                Card(
                                    onClick = { vm.classer(operation.id, element.enveloppe.id) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(containerColor = Teintes.Piste),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Text(
                                        element.enveloppe.nom,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Teintes.Encre,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
