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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import bf.alex.argent.data.Enveloppe
import bf.alex.argent.data.Famille
import bf.alex.argent.data.RegleAlimentation

/**
 * Le reglage des enveloppes. La regle des trois quotidiennes ne vit pas
 * dans la documentation mais dans cet ecran : elle n'interdit rien, elle
 * annonce le prix.
 */
@Composable
fun ReglageEcran(
    vm: ArgentViewModel,
    onRetour: () -> Unit
) {
    val enveloppes by vm.enveloppes.collectAsState()
    val objectif by vm.objectif.collectAsState()
    val nombreQuotidiennes by vm.nombreQuotidiennes.collectAsState()

    var enEdition by remember { mutableStateOf<Enveloppe?>(null) }
    var ajoutOuvert by remember { mutableStateOf(false) }
    var objectifOuvert by remember { mutableStateOf(false) }
    var equilibre by remember { mutableStateOf<Pair<Long, Long>?>(null) }

    val idEpargne = objectif?.enveloppeId
    val quotidiennes = enveloppes.filter { it.enveloppe.famille == Famille.QUOTIDIENNE }
    val reservees = enveloppes.filter { it.enveloppe.famille == Famille.RESERVEE }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        EnTete("Mes enveloppes", onRetour = onRetour)
        Spacer(Modifier.height(12.dp))
        Text(
            "L'ordre d'affichage est aussi l'ordre de service lors d'une rentree.",
            style = MaterialTheme.typography.bodySmall,
            color = Teintes.Attenue
        )

        Spacer(Modifier.height(20.dp))
        TitreSection("A surveiller", suffixe = "$nombreQuotidiennes sur 3")
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quotidiennes.forEach { element ->
                LigneAction(
                    titre = element.enveloppe.nom,
                    sousTitre = if (element.enveloppe.plafond > 0)
                        "plafond ${formaterFcfa(element.enveloppe.plafond)} par mois"
                    else "plafond a definir",
                    onClick = { enEdition = element.enveloppe }
                )
            }
        }

        if (nombreQuotidiennes >= 3) {
            Spacer(Modifier.height(8.dp))
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Teintes.AmbreVoile),
                border = BorderStroke(1.dp, Teintes.AmbreLigne),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Text(
                    "Une quatrieme enveloppe quotidienne ajoute une decision a chaque " +
                        "saisie. L'ajout reste possible, mais il se paie.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Teintes.AmbreEncre,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        TitreSection("Reserve")
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            reservees.forEach { element ->
                LigneAction(
                    titre = element.enveloppe.nom,
                    sousTitre = decrireRegle(
                        element.enveloppe.regleAlimentation,
                        element.enveloppe.valeurRegle
                    ) + if (element.enveloppe.id == idEpargne) ", servie en premier" else "",
                    onClick = { enEdition = element.enveloppe }
                )
            }
        }

        if (objectif != null) {
            Spacer(Modifier.height(22.dp))
            TitreSection("Objectif d'epargne")
            Spacer(Modifier.height(8.dp))
            LigneAction(
                titre = objectif?.nom ?: "A definir",
                sousTitre = if ((objectif?.montantCible ?: 0L) > 0)
                    "cible ${formaterFcfa(objectif!!.montantCible)}"
                else "montant cible a definir",
                onClick = { objectifOuvert = true }
            )
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "Non affecte existe toujours et ne se supprime pas : c'est la que tombe " +
                "ce qui n'a ete donne a personne.",
            style = MaterialTheme.typography.bodySmall,
            color = Teintes.Attenue
        )

        Spacer(Modifier.height(20.dp))
        BoutonSecondaire("Ajouter une enveloppe") { ajoutOuvert = true }

        Spacer(Modifier.height(24.dp))
        TitreSection("Controle")
        Spacer(Modifier.height(8.dp))
        LigneAction(
            titre = "Verifier l'equilibre",
            sousTitre = equilibre?.let { (c, e) ->
                if (c == e) "Comptes et enveloppes concordent : ${formaterFcfa(c)}"
                else "Ecart detecte : comptes ${formaterFcfa(c)}, enveloppes ${formaterFcfa(e)}"
            } ?: "La somme des comptes doit egaler la somme des enveloppes",
            onClick = { vm.verifierEquilibre { c, e -> equilibre = c to e } }
        )
        Spacer(Modifier.height(24.dp))
    }

    enEdition?.let { enveloppe ->
        DialogueEnveloppe(
            enveloppe = enveloppe,
            onFermer = { enEdition = null },
            onValider = { modifiee ->
                vm.majEnveloppe(modifiee)
                enEdition = null
            }
        )
    }

    if (ajoutOuvert) {
        DialogueAjout(
            onFermer = { ajoutOuvert = false },
            onValider = { nouvelle ->
                vm.ajouterEnveloppe(nouvelle)
                ajoutOuvert = false
            }
        )
    }

    if (objectifOuvert && objectif != null) {
        DialogueObjectif(
            nomInitial = objectif!!.nom,
            cibleInitiale = objectif!!.montantCible,
            onFermer = { objectifOuvert = false },
            onValider = { nom, cible ->
                vm.definirObjectif(nom, cible, objectif!!.enveloppeId)
                objectifOuvert = false
            }
        )
    }
}

@Composable
private fun DialogueEnveloppe(
    enveloppe: Enveloppe,
    onFermer: () -> Unit,
    onValider: (Enveloppe) -> Unit
) {
    var nom by remember { mutableStateOf(enveloppe.nom) }
    var plafond by remember {
        mutableStateOf(if (enveloppe.plafond > 0) enveloppe.plafond.toString() else "")
    }
    var regle by remember { mutableStateOf(enveloppe.regleAlimentation) }
    var valeur by remember {
        mutableStateOf(if (enveloppe.valeurRegle > 0) enveloppe.valeurRegle.toString() else "")
    }

    AlertDialog(
        onDismissRequest = onFermer,
        containerColor = Teintes.Surface,
        title = { Text(enveloppe.nom, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                OutlinedTextField(
                    value = nom,
                    onValueChange = { nom = it },
                    label = { Text("Nom") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                when (enveloppe.famille) {
                    Famille.QUOTIDIENNE -> OutlinedTextField(
                        value = plafond,
                        onValueChange = { entree -> plafond = entree.filter { it.isDigit() } },
                        label = { Text("Plafond par mois, en FCFA") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Famille.RESERVEE -> Column {
                        Text(
                            "Comment elle se remplit",
                            style = MaterialTheme.typography.bodySmall,
                            color = Teintes.Attenue
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RegleAlimentation.entries.forEach { option ->
                                val actif = option == regle
                                Card(
                                    onClick = { regle = option },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (actif) Teintes.OcreVoile else Teintes.Surface
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (actif) Teintes.Ocre else Teintes.Ligne
                                    ),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Text(
                                        when (option) {
                                            RegleAlimentation.POURCENTAGE -> "%"
                                            RegleAlimentation.MONTANT_FIXE -> "Fixe"
                                            RegleAlimentation.MANUELLE -> "Manuel"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (actif) Teintes.OcreSombre else Teintes.Encre,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                        if (regle != RegleAlimentation.MANUELLE) {
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = valeur,
                                onValueChange = { entree -> valeur = entree.filter { it.isDigit() } },
                                label = {
                                    Text(
                                        if (regle == RegleAlimentation.POURCENTAGE)
                                            "Pourcentage de chaque rentree"
                                        else "Montant par rentree, en FCFA"
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Famille.RELIQUAT -> Text(
                        "Le reliquat ne se configure pas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Teintes.Attenue
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onValider(
                    enveloppe.copy(
                        nom = nom.ifBlank { enveloppe.nom },
                        plafond = plafond.toLongOrNull() ?: 0L,
                        regleAlimentation = regle,
                        valeurRegle = valeur.toLongOrNull() ?: 0L
                    )
                )
            }) { Text("Enregistrer", color = Teintes.Ocre, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onFermer) { Text("Annuler", color = Teintes.Attenue) }
        }
    )
}

@Composable
private fun DialogueAjout(
    onFermer: () -> Unit,
    onValider: (Enveloppe) -> Unit
) {
    var nom by remember { mutableStateOf("") }
    var famille by remember { mutableStateOf(Famille.QUOTIDIENNE) }

    AlertDialog(
        onDismissRequest = onFermer,
        containerColor = Teintes.Surface,
        title = { Text("Nouvelle enveloppe", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                OutlinedTextField(
                    value = nom,
                    onValueChange = { nom = it },
                    label = { Text("Nom") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Famille.QUOTIDIENNE, Famille.RESERVEE).forEach { option ->
                        val actif = option == famille
                        Card(
                            onClick = { famille = option },
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (actif) Teintes.OcreVoile else Teintes.Surface
                            ),
                            border = BorderStroke(1.dp, if (actif) Teintes.Ocre else Teintes.Ligne),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Text(
                                if (option == Famille.QUOTIDIENNE) "A surveiller" else "Reserve",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (actif) Teintes.OcreSombre else Teintes.Encre,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onValider(Enveloppe(nom = nom.trim(), famille = famille)) },
                enabled = nom.isNotBlank()
            ) { Text("Ajouter", color = Teintes.Ocre, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onFermer) { Text("Annuler", color = Teintes.Attenue) }
        }
    )
}

@Composable
private fun DialogueObjectif(
    nomInitial: String,
    cibleInitiale: Long,
    onFermer: () -> Unit,
    onValider: (String, Long) -> Unit
) {
    var nom by remember { mutableStateOf(nomInitial) }
    var cible by remember {
        mutableStateOf(if (cibleInitiale > 0) cibleInitiale.toString() else "")
    }

    AlertDialog(
        onDismissRequest = onFermer,
        containerColor = Teintes.Surface,
        title = { Text("Objectif d'epargne", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                OutlinedTextField(
                    value = nom,
                    onValueChange = { nom = it },
                    label = { Text("Ce que l'epargne finance") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = cible,
                    onValueChange = { entree -> cible = entree.filter { it.isDigit() } },
                    label = { Text("Montant a atteindre, en FCFA") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onValider(nom.trim(), cible.toLongOrNull() ?: 0L) }) {
                Text("Enregistrer", color = Teintes.Ocre, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onFermer) { Text("Annuler", color = Teintes.Attenue) }
        }
    )
}
