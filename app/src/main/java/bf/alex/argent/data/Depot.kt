package bf.alex.argent.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

/** Ce que repond le depot quand on tente d'enregistrer une depense. */
sealed interface ResultatDepense {
    data object Enregistree : ResultatDepense

    /**
     * Regle 2 : une enveloppe vide ne bloque pas, elle demande un arbitrage.
     * [sources] est vide quand aucune enveloppe ne peut couvrir le manque ;
     * l'interface propose alors d'accepter le negatif, jamais de refuser.
     */
    data class ArbitrageRequis(
        val manque: Long,
        val sources: List<EnveloppeAvecSolde>
    ) : ResultatDepense

    data class Invalide(val raison: String) : ResultatDepense
}

/**
 * Toutes les regles metier vivent ici. Les ecrans n'appellent que ce depot,
 * et aucun ecran ne construit d'operation lui-meme.
 */
class Depot(private val base: ArgentDatabase) {

    private val enveloppes = base.enveloppes()
    private val comptes = base.comptes()
    private val operations = base.operations()
    private val objectifs = base.objectifs()

    // ---------------------------------------------------------------- lectures

    fun fluxEnveloppes(): Flow<List<EnveloppeAvecSolde>> =
        enveloppes.avecSoldes(debutDuMois())

    fun fluxEnveloppe(id: Long): Flow<EnveloppeAvecSolde?> =
        enveloppes.avecSolde(id, debutDuMois())

    fun fluxComptes(): Flow<List<CompteAvecSolde>> = comptes.avecSoldes()

    fun fluxObjectif(): Flow<Objectif?> = objectifs.principal()

    fun fluxOperations(limite: Int = 50): Flow<List<OperationAffichee>> =
        operations.dernieres(limite)

    fun fluxOperationsDeLEnveloppe(id: Long): Flow<List<OperationAffichee>> =
        operations.pourEnveloppe(id)

    fun fluxNombreQuotidiennes(): Flow<Int> = enveloppes.nombreQuotidiennes()

    fun fluxNombreAClasser(): Flow<Int> = operations.nombreAClasser()

    fun fluxAClasser(): Flow<List<Operation>> = operations.aClasser()

    // ---------------------------------------------------------------- depenses

    /**
     * Tente d'enregistrer une depense. Si l'enveloppe ne couvre pas le montant,
     * rien n'est ecrit et [ResultatDepense.ArbitrageRequis] est renvoye :
     * c'est l'ecran d'arbitrage qui conclura via [enregistrerDepenseAvecArbitrage].
     *
     * Une [enveloppeId] nulle imputera la depense au reliquat et la marquera
     * a classer, pour ne jamais perdre une saisie (regle 4).
     */
    suspend fun tenterDepense(
        enveloppeId: Long?,
        compteId: Long,
        montant: Long,
        libelle: String? = null,
        date: Long = System.currentTimeMillis()
    ): ResultatDepense {
        if (montant <= 0) return ResultatDepense.Invalide("Le montant doit etre positif.")

        if (enveloppeId == null) {
            val reliquat = enveloppes.reliquat()
                ?: return ResultatDepense.Invalide("Le reliquat est introuvable.")
            operations.inserer(
                Operation(
                    type = TypeOperation.DEPENSE,
                    montant = montant,
                    date = date,
                    compteSourceId = compteId,
                    enveloppeSourceId = reliquat.id,
                    libelle = libelle,
                    aClasser = true
                )
            )
            return ResultatDepense.Enregistree
        }

        val solde = enveloppes.soldeUneFois(enveloppeId)
        if (montant > solde) {
            val manque = montant - solde
            return ResultatDepense.ArbitrageRequis(
                manque = manque,
                sources = sourcesPossibles(enveloppeId, manque)
            )
        }

        operations.inserer(
            Operation(
                type = TypeOperation.DEPENSE,
                montant = montant,
                date = date,
                compteSourceId = compteId,
                enveloppeSourceId = enveloppeId,
                libelle = libelle
            )
        )
        return ResultatDepense.Enregistree
    }

    /**
     * Conclut une depense qui depasse son enveloppe. Deux operations liees,
     * ecrites ensemble : l'affectation qui comble le manque, puis la depense.
     *
     * [sourceId] nul signifie que l'utilisateur accepte le negatif : seule la
     * depense est ecrite, et l'enveloppe passe sous zero. C'est volontaire :
     * l'argent est reellement parti du compte, le cacher serait un mensonge.
     */
    suspend fun enregistrerDepenseAvecArbitrage(
        enveloppeId: Long,
        compteId: Long,
        montant: Long,
        manque: Long,
        sourceId: Long?,
        libelle: String? = null,
        date: Long = System.currentTimeMillis()
    ) {
        val aEcrire = mutableListOf<Operation>()

        if (sourceId != null && manque > 0) {
            aEcrire += Operation(
                type = TypeOperation.AFFECTATION,
                montant = manque,
                date = date,
                enveloppeSourceId = sourceId,
                enveloppeDestId = enveloppeId,
                libelle = "Arbitrage"
            )
        }

        aEcrire += Operation(
            type = TypeOperation.DEPENSE,
            montant = montant,
            date = date,
            compteSourceId = compteId,
            enveloppeSourceId = enveloppeId,
            libelle = libelle
        )

        base.withTransaction { operations.insererPlusieurs(aEcrire) }
    }

    /**
     * Les enveloppes ou l'on peut puiser. L'enveloppe cible est exclue, et
     * celle qui porte un objectif d'epargne ne figure jamais dans la liste :
     * sans cela, la regle "servie en premier" ne vaudrait rien.
     */
    suspend fun sourcesPossibles(enveloppeCibleId: Long, manque: Long): List<EnveloppeAvecSolde> {
        val idEpargne = objectifs.principalUneFois()?.enveloppeId
        return enveloppes.toutesUneFois()
            .filter { it.id != enveloppeCibleId && it.id != idEpargne }
            .mapNotNull { enveloppe ->
                val solde = enveloppes.soldeUneFois(enveloppe.id)
                if (solde <= 0) null
                else EnveloppeAvecSolde(enveloppe, solde, 0)
            }
            .sortedWith(
                compareByDescending<EnveloppeAvecSolde> { it.solde >= manque }
                    .thenByDescending { it.solde }
            )
    }

    // ---------------------------------------------------------------- rentrees

    /**
     * Repartition proposee pour une rentree, dans l'ordre de service des
     * enveloppes (regle 1 : l'epargne d'abord, puis les reservees).
     * Rien n'est propose pour les quotidiennes : c'est a l'utilisateur de
     * decider combien il met dans ce qu'il va depenser.
     */
    suspend fun repartitionProposee(montant: Long): Map<Long, Long> {
        val proposition = linkedMapOf<Long, Long>()
        var reste = montant

        enveloppes.toutesUneFois()
            .filter { it.famille == Famille.RESERVEE }
            .sortedBy { it.ordre }
            .forEach { enveloppe ->
                val voulu = when (enveloppe.regleAlimentation) {
                    RegleAlimentation.POURCENTAGE ->
                        montant * enveloppe.valeurRegle / 100
                    RegleAlimentation.MONTANT_FIXE -> enveloppe.valeurRegle
                    RegleAlimentation.MANUELLE -> 0L
                }
                val accorde = voulu.coerceIn(0, reste)
                if (accorde > 0) {
                    proposition[enveloppe.id] = accorde
                    reste -= accorde
                }
            }

        return proposition
    }

    /**
     * Enregistre une rentree et sa repartition. La rentree arrive d'abord
     * entierement dans le reliquat, puis chaque affectation la distribue.
     * Ce qui n'est pas distribue reste donc visible dans "Non affecte",
     * sans traitement particulier.
     */
    suspend fun enregistrerRentree(
        compteId: Long,
        montant: Long,
        repartition: Map<Long, Long>,
        libelle: String? = null,
        date: Long = System.currentTimeMillis()
    ): Result<Unit> {
        if (montant <= 0) return Result.failure(IllegalArgumentException("Montant invalide."))

        val reliquat = enveloppes.reliquat()
            ?: return Result.failure(IllegalStateException("Le reliquat est introuvable."))

        val distribue = repartition.values.filter { it > 0 }.sum()
        if (distribue > montant) {
            return Result.failure(IllegalArgumentException("La repartition depasse la rentree."))
        }

        val aEcrire = mutableListOf(
            Operation(
                type = TypeOperation.RENTREE,
                montant = montant,
                date = date,
                compteDestId = compteId,
                enveloppeDestId = reliquat.id,
                libelle = libelle
            )
        )

        repartition.filterValues { it > 0 }.forEach { (enveloppeId, part) ->
            if (enveloppeId != reliquat.id) {
                aEcrire += Operation(
                    type = TypeOperation.AFFECTATION,
                    montant = part,
                    date = date,
                    enveloppeSourceId = reliquat.id,
                    enveloppeDestId = enveloppeId,
                    libelle = "Repartition"
                )
            }
        }

        base.withTransaction { operations.insererPlusieurs(aEcrire) }
        return Result.success(Unit)
    }

    // ------------------------------------------------------------ deplacements

    suspend fun deplacerEntreEnveloppes(sourceId: Long, destId: Long, montant: Long): Result<Unit> {
        if (montant <= 0) return Result.failure(IllegalArgumentException("Montant invalide."))
        if (sourceId == destId) return Result.failure(IllegalArgumentException("Meme enveloppe."))
        operations.inserer(
            Operation(
                type = TypeOperation.AFFECTATION,
                montant = montant,
                date = System.currentTimeMillis(),
                enveloppeSourceId = sourceId,
                enveloppeDestId = destId
            )
        )
        return Result.success(Unit)
    }

    /** Un retrait d'especes : l'argent change de compte, aucune enveloppe ne bouge. */
    suspend fun transfererEntreComptes(sourceId: Long, destId: Long, montant: Long): Result<Unit> {
        if (montant <= 0) return Result.failure(IllegalArgumentException("Montant invalide."))
        if (sourceId == destId) return Result.failure(IllegalArgumentException("Meme compte."))
        operations.inserer(
            Operation(
                type = TypeOperation.TRANSFERT,
                montant = montant,
                date = System.currentTimeMillis(),
                compteSourceId = sourceId,
                compteDestId = destId
            )
        )
        return Result.success(Unit)
    }

    /** Range une depense restee a classer dans sa vraie enveloppe. */
    suspend fun classer(operationId: Long, enveloppeId: Long): Result<Unit> {
        val operation = operations.parId(operationId)
            ?: return Result.failure(IllegalStateException("Operation introuvable."))
        operations.maj(
            operation.copy(enveloppeSourceId = enveloppeId, aClasser = false)
        )
        return Result.success(Unit)
    }

    // ------------------------------------------------------------- enveloppes

    suspend fun ajouterEnveloppe(enveloppe: Enveloppe): Long {
        val ordre = enveloppes.toutesUneFois().maxOfOrNull { it.ordre } ?: 0
        return enveloppes.inserer(enveloppe.copy(ordre = ordre + 1))
    }

    suspend fun majEnveloppe(enveloppe: Enveloppe) = enveloppes.maj(enveloppe)

    suspend fun definirObjectif(nom: String, montantCible: Long, enveloppeId: Long) {
        val existant = objectifs.principalUneFois()
        if (existant == null) {
            objectifs.inserer(
                Objectif(nom = nom, montantCible = montantCible, enveloppeId = enveloppeId)
            )
        } else {
            objectifs.maj(existant.copy(nom = nom, montantCible = montantCible))
        }
    }

    // ----------------------------------------------------------- verifications

    /**
     * Invariant du modele : la somme des comptes egale la somme des enveloppes.
     * Si cette fonction renvoie false, une operation a ete ecrite sans respecter
     * la symetrie source/destination. C'est le test le plus utile du projet.
     */
    suspend fun equilibre(): Pair<Long, Long> =
        operations.totalComptes() to operations.totalEnveloppes()

    suspend fun estEquilibre(): Boolean {
        val (c, e) = equilibre()
        return c == e
    }

    // ------------------------------------------------------- premier lancement

    /**
     * Cree la structure validee : deux comptes et les sept enveloppes.
     * Aucun montant n'est invente : plafonds, regles et objectif sont a zero
     * et se saisissent dans l'ecran de reglage.
     */
    suspend fun initialiserSiVide() {
        if (comptes.nombre() == 0) {
            comptes.insererPlusieurs(
                listOf(
                    Compte(nom = "Mobile money", type = TypeCompte.MOBILE_MONEY),
                    Compte(nom = "Especes", type = TypeCompte.ESPECES)
                )
            )
        }

        if (enveloppes.nombre() == 0) {
            enveloppes.insererPlusieurs(
                listOf(
                    Enveloppe(
                        nom = "Epargne objectif",
                        famille = Famille.RESERVEE,
                        regleAlimentation = RegleAlimentation.POURCENTAGE,
                        valeurRegle = 0,
                        ordre = 0
                    ),
                    Enveloppe(
                        nom = "Connexion et data",
                        famille = Famille.RESERVEE,
                        regleAlimentation = RegleAlimentation.MONTANT_FIXE,
                        valeurRegle = 0,
                        ordre = 1
                    ),
                    Enveloppe(
                        nom = "Frais d'etudes",
                        famille = Famille.RESERVEE,
                        regleAlimentation = RegleAlimentation.MANUELLE,
                        ordre = 2
                    ),
                    Enveloppe(nom = "Transport", famille = Famille.QUOTIDIENNE, ordre = 3),
                    Enveloppe(nom = "Nourriture", famille = Famille.QUOTIDIENNE, ordre = 4),
                    Enveloppe(nom = "Divers et social", famille = Famille.QUOTIDIENNE, ordre = 5),
                    Enveloppe(nom = "Non affecte", famille = Famille.RELIQUAT, ordre = 6)
                )
            )

            val epargne = enveloppes.toutesUneFois().firstOrNull { it.ordre == 0 }
            if (epargne != null && objectifs.nombre() == 0) {
                objectifs.inserer(
                    Objectif(nom = "A definir", montantCible = 0, enveloppeId = epargne.id)
                )
            }
        }
    }

    companion object {
        /** Debut du mois en cours, pour les barres de plafond. */
        fun debutDuMois(): Long =
            LocalDate.now()
                .withDayOfMonth(1)
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
    }
}
