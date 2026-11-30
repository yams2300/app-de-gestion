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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bf.alex.argent.data.Famille

/**
 * Regle 1 : l'epargne est servie en premier. L'application propose sa part
 * avant toute autre repartition, et les enveloppes sont presentees dans
 * leur ordre de service, pas dans un ordre alphabetique.
 */
@Composable
fun RentreeEcran(
    vm: ArgentViewModel,
    onRetour: () -> Unit,
    onTermine: () -> Unit
) {
    val enveloppes by vm.enveloppes.collectAsState()
    val comptes by vm.comptes.collectAsState()
    val objectif by vm.objectif.collectAsState()

    var etape by remember { mutableStateOf(1) }
    var saisie by remember { mutableStateOf("") }
    var compteId by remember { mutableStateOf<Long?>(null) }
    val parts = remember { mutableStateMapOf<Long, String>() }

    LaunchedEffect(comptes) {
        if (compteId == null) compteId = comptes.firstOrNull()?.compte?.id
    }

    val montant = saisie.toLongOrNull() ?: 0L
    val distribue = parts.values.sumOf { it.toLongOrNull() ?: 0L }
    val reste = montant - distribue

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        EnTete(
            if (etape == 1) "Rentree recue" else "Repartir la rentree",
            onRetour = { if (etape == 2) etape = 1 else onRetour() }
        )
        Spacer(Modifier.height(16.dp))

        if (etape == 1) {
            Text("MONTANT RECU", style = MaterialTheme.typography.labelSmall, color = Teintes.Attenue)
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
            Text("SUR QUEL COMPTE", style = MaterialTheme.typography.labelSmall, color = Teintes.Attenue)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                comptes.forEach { element ->
                    val actif = element.compte.id == compteId
                    Card(
                        onClick = { compteId = element.compte.id },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (actif) Teintes.OcreVoile else Teintes.Surface
                        ),
                        border = BorderStroke(
                            if (actif) 2.dp else 1.dp,
                            if (actif) Teintes.Ocre else Teintes.Ligne
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Text(
                            element.compte.nom,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (actif) Teintes.OcreSombre else Teintes.Encre,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            PaveNumerique(
                onChiffre = { touche ->
                    val candidat = (saisie + touche).trimStart('0')
                    if (candidat.length <= 12) saisie = candidat
                },
                onEffacer = { saisie = saisie.dropLast(1) }
            )

            Spacer(Modifier.height(12.dp))
            BoutonPrincipal(texte = "Repartir", actif = montant > 0 && compteId != null) {
                vm.chargerRepartitionProposee(montant) { proposition ->
                    parts.clear()
                    proposition.forEach { (id, part) -> parts[id] = part.toString() }
                    etape = 2
                }
            }
            Spacer(Modifier.height(20.dp))
            return@Column
        }

        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Teintes.Surface),
            border = BorderStroke(1.dp, Teintes.Ligne),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    "Recu sur ${comptes.firstOrNull { it.compte.id == compteId }?.compte?.nom ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Teintes.Attenue
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    formaterFcfa(montant),
                    style = MaterialTheme.typography.titleLarge,
                    color = Teintes.Encre
                )
            }
        }

        val idEpargne = objectif?.enveloppeId
        val epargne = enveloppes.firstOrNull { it.enveloppe.id == idEpargne }
        val autresReservees = enveloppes.filter {
            it.enveloppe.famille == Famille.RESERVEE && it.enveloppe.id != idEpargne
        }
        val quotidiennes = enveloppes.filter { it.enveloppe.famille == Famille.QUOTIDIENNE }

        if (epargne != null) {
            Spacer(Modifier.height(22.dp))
            TitreSection("Servie en premier", couleur = Teintes.Vert)
            Spacer(Modifier.height(8.dp))
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Teintes.VertVoile),
                border = BorderStroke(2.dp, Teintes.Vert),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    LignePart(
                        nom = epargne.enveloppe.nom,
                        valeur = parts[epargne.enveloppe.id] ?: "",
                        accent = true,
                        onValeur = { parts[epargne.enveloppe.id] = it }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Regle appliquee : ${decrireRegle(
                            epargne.enveloppe.regleAlimentation,
                            epargne.enveloppe.valeurRegle
                        )}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Teintes.VertSombre
                    )
                }
            }
        }

        if (autresReservees.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            TitreSection("Reserve")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                autresReservees.forEach { element ->
                    LignePart(
                        nom = element.enveloppe.nom,
                        valeur = parts[element.enveloppe.id] ?: "",
                        onValeur = { parts[element.enveloppe.id] = it }
                    )
                }
            }
        }

        if (quotidiennes.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            TitreSection("A surveiller")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quotidiennes.forEach { element ->
                    LignePart(
                        nom = element.enveloppe.nom,
                        valeur = parts[element.enveloppe.id] ?: "",
                        onValeur = { parts[element.enveloppe.id] = it }
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = Teintes.Ligne)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(
                "Reste a repartir",
                style = MaterialTheme.typography.bodyMedium,
                color = Teintes.Attenue,
                modifier = Modifier.weight(1f)
            )
            Text(
                formaterFcfa(reste),
                style = MaterialTheme.typography.titleLarge,
                color = if (reste < 0) Teintes.Rouge else Teintes.Encre
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (reste < 0) "La repartition depasse la rentree."
            else "Le reste ira dans Non affecte.",
            style = MaterialTheme.typography.bodySmall,
            color = if (reste < 0) Teintes.Rouge else Teintes.Attenue
        )

        Spacer(Modifier.height(16.dp))
        BoutonPrincipal(texte = "Enregistrer la repartition", actif = reste >= 0 && montant > 0) {
            val compte = compteId ?: return@BoutonPrincipal
            val repartition = parts.mapNotNull { (id, texte) ->
                val valeur = texte.toLongOrNull() ?: 0L
                if (valeur > 0) id to valeur else null
            }.toMap()
            vm.enregistrerRentree(compte, montant, repartition) { onTermine() }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun LignePart(
    nom: String,
    valeur: String,
    accent: Boolean = false,
    onValeur: (String) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            nom,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Normal,
            color = Teintes.Encre,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = valeur,
            onValueChange = { entree -> onValeur(entree.filter { it.isDigit() }) },
            modifier = Modifier.width(124.dp),
            singleLine = true,
            placeholder = { Text("0", textAlign = TextAlign.End, color = Teintes.Attenue) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(9.dp),
            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (accent) Teintes.Vert else Teintes.Ocre,
                unfocusedBorderColor = if (accent) Teintes.VertLigne else Teintes.LigneForte,
                focusedContainerColor = Teintes.Surface,
                unfocusedContainerColor = Teintes.Surface
            )
        )
    }
}
