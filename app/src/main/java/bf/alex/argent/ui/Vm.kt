package bf.alex.argent.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import bf.alex.argent.data.Depot
import bf.alex.argent.data.Enveloppe
import bf.alex.argent.data.EnveloppeAvecSolde
import bf.alex.argent.data.Objectif
import bf.alex.argent.data.Operation
import bf.alex.argent.data.OperationAffichee
import bf.alex.argent.data.ResultatDepense
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Un seul ViewModel pour toute la V1. L'application est petite et tous les
 * ecrans lisent les memes enveloppes : plusieurs ViewModels obligeraient a
 * dupliquer ces flux sans rien simplifier.
 */
class ArgentViewModel(private val depot: Depot) : ViewModel() {

    val enveloppes: StateFlow<List<EnveloppeAvecSolde>> =
        depot.fluxEnveloppes()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val comptes = depot.fluxComptes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val objectif: StateFlow<Objectif?> = depot.fluxObjectif()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val nombreAClasser: StateFlow<Int> = depot.fluxNombreAClasser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val nombreQuotidiennes: StateFlow<Int> = depot.fluxNombreQuotidiennes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val fluxAClasserEtat: StateFlow<List<Operation>> = depot.fluxAClasser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        viewModelScope.launch { depot.initialiserSiVide() }
    }

    fun messageLu() { _message.value = null }

    fun enveloppe(id: Long): EnveloppeAvecSolde? =
        enveloppes.value.firstOrNull { it.enveloppe.id == id }

    fun operationsDe(id: Long): Flow<List<OperationAffichee>> =
        depot.fluxOperationsDeLEnveloppe(id)

    // ---------------------------------------------------------------- depenses

    fun noterDepense(
        enveloppeId: Long?,
        compteId: Long,
        montant: Long,
        libelle: String? = null,
        surResultat: (ResultatDepense) -> Unit
    ) = viewModelScope.launch {
        val resultat = depot.tenterDepense(enveloppeId, compteId, montant, libelle)
        if (resultat is ResultatDepense.Enregistree) _message.value = "Depense enregistree."
        surResultat(resultat)
    }

    fun conclureAvecArbitrage(
        enveloppeId: Long,
        compteId: Long,
        montant: Long,
        manque: Long,
        sourceId: Long?,
        apres: () -> Unit
    ) = viewModelScope.launch {
        depot.enregistrerDepenseAvecArbitrage(
            enveloppeId = enveloppeId,
            compteId = compteId,
            montant = montant,
            manque = manque,
            sourceId = sourceId
        )
        _message.value =
            if (sourceId == null) "Depense enregistree, l'enveloppe est en negatif."
            else "Depense enregistree et manque comble."
        apres()
    }

    fun chargerSources(
        enveloppeId: Long,
        manque: Long,
        puis: (List<EnveloppeAvecSolde>) -> Unit
    ) = viewModelScope.launch { puis(depot.sourcesPossibles(enveloppeId, manque)) }

    // ---------------------------------------------------------------- rentrees

    fun chargerRepartitionProposee(montant: Long, puis: (Map<Long, Long>) -> Unit) =
        viewModelScope.launch { puis(depot.repartitionProposee(montant)) }

    fun enregistrerRentree(
        compteId: Long,
        montant: Long,
        repartition: Map<Long, Long>,
        apres: () -> Unit
    ) = viewModelScope.launch {
        depot.enregistrerRentree(compteId, montant, repartition)
            .onSuccess {
                _message.value = "Rentree repartie."
                apres()
            }
            .onFailure { _message.value = it.message ?: "Repartition impossible." }
    }

    // ------------------------------------------------------------ deplacements

    fun deplacer(sourceId: Long, destId: Long, montant: Long, apres: () -> Unit = {}) =
        viewModelScope.launch {
            depot.deplacerEntreEnveloppes(sourceId, destId, montant)
                .onSuccess {
                    _message.value = "Montant deplace."
                    apres()
                }
                .onFailure { _message.value = it.message ?: "Deplacement impossible." }
        }

    fun transferer(sourceId: Long, destId: Long, montant: Long, apres: () -> Unit = {}) =
        viewModelScope.launch {
            depot.transfererEntreComptes(sourceId, destId, montant)
                .onSuccess {
                    _message.value = "Transfert enregistre."
                    apres()
                }
                .onFailure { _message.value = it.message ?: "Transfert impossible." }
        }

    fun classer(operationId: Long, enveloppeId: Long) = viewModelScope.launch {
        depot.classer(operationId, enveloppeId)
    }

    // ------------------------------------------------------------- enveloppes

    fun majEnveloppe(enveloppe: Enveloppe) = viewModelScope.launch {
        depot.majEnveloppe(enveloppe)
        _message.value = "Enveloppe mise a jour."
    }

    fun ajouterEnveloppe(enveloppe: Enveloppe) = viewModelScope.launch {
        depot.ajouterEnveloppe(enveloppe)
    }

    fun definirObjectif(nom: String, montantCible: Long, enveloppeId: Long) =
        viewModelScope.launch { depot.definirObjectif(nom, montantCible, enveloppeId) }

    /** Controle de l'invariant, affiche dans l'ecran de reglage. */
    fun verifierEquilibre(puis: (Long, Long) -> Unit) = viewModelScope.launch {
        val (comptes, enveloppes) = depot.equilibre()
        puis(comptes, enveloppes)
    }

    companion object {
        fun fabrique(depot: Depot): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ArgentViewModel(depot) as T
            }
    }
}
