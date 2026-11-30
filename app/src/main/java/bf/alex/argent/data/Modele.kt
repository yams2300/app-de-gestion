package bf.alex.argent.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

/** Ou se trouve l'argent. */
enum class TypeCompte { MOBILE_MONEY, ESPECES }

/**
 * Le moment ou une enveloppe est servie lors d'une rentree.
 * RESERVEE   : servie avant tout le reste, ne se surveille pas au quotidien.
 * QUOTIDIENNE: plafonnee, surveillee a chaque depense, limitee a trois dans l'interface.
 * RELIQUAT   : "Non affecte", unique, ni supprimable ni configurable.
 */
enum class Famille { RESERVEE, QUOTIDIENNE, RELIQUAT }

/** Comment une enveloppe reservee se remplit a chaque rentree. */
enum class RegleAlimentation { POURCENTAGE, MONTANT_FIXE, MANUELLE }

/**
 * Les quatre types d'operation. La regle est uniforme :
 * "source" = la ou l'argent part, "dest" = la ou il arrive.
 *
 * DEPENSE     : compteSource + enveloppeSource  (les deux baissent)
 * RENTREE     : compteDest   + enveloppeDest    (les deux montent)
 * TRANSFERT   : compteSource + compteDest       (aucune enveloppe ne bouge)
 * AFFECTATION : enveloppeSource + enveloppeDest (aucun compte ne bouge)
 *
 * Consequence utile : la somme des comptes est toujours egale a la somme
 * des enveloppes, quel que soit l'historique. Voir Depot.verifierEquilibre.
 */
enum class TypeOperation { DEPENSE, RENTREE, TRANSFERT, AFFECTATION }

/** Comment l'operation est entree. SMS est prevu pour la V2. */
enum class Origine { MANUELLE, SMS }

@Entity(tableName = "compte")
data class Compte(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nom: String,
    val type: TypeCompte,
    val actif: Boolean = true
)

@Entity(tableName = "enveloppe")
data class Enveloppe(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nom: String,
    val famille: Famille,
    /** Montant cible par mois. 0 = pas de plafond (cas des reservees et du reliquat). */
    val plafond: Long = 0,
    val regleAlimentation: RegleAlimentation = RegleAlimentation.MANUELLE,
    /** Le pourcentage (0-100) ou le montant fixe de la regle. */
    val valeurRegle: Long = 0,
    /** Ordre d'affichage, et aussi ordre de service lors d'une rentree. */
    val ordre: Int = 0
)

@Entity(
    tableName = "operation",
    indices = [
        Index(value = ["refSms"], unique = true),
        Index(value = ["date"]),
        Index(value = ["enveloppeSourceId"]),
        Index(value = ["enveloppeDestId"])
    ]
)
data class Operation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TypeOperation,
    /** Entier en francs CFA, toujours positif. Jamais un Float : le FCFA ne se divise pas. */
    val montant: Long,
    /** Horodatage en millisecondes. */
    val date: Long,
    val compteSourceId: Long? = null,
    val compteDestId: Long? = null,
    val enveloppeSourceId: Long? = null,
    val enveloppeDestId: Long? = null,
    val libelle: String? = null,
    val origine: Origine = Origine.MANUELLE,
    /**
     * Regle 4 : une depense dont l'enveloppe est incertaine est imputee au
     * reliquat et marquee a classer, pour ne jamais bloquer la saisie.
     */
    @ColumnInfo(defaultValue = "0") val aClasser: Boolean = false,
    /** Unicite garantie par l'index : un SMS relu ne cree pas de doublon. */
    val refSms: String? = null
)

@Entity(tableName = "objectif")
data class Objectif(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nom: String,
    val montantCible: Long,
    val enveloppeId: Long,
    val dateCible: Long? = null
)

/** Une enveloppe avec ses montants calcules, jamais stockes. */
data class EnveloppeAvecSolde(
    @Embedded val enveloppe: Enveloppe,
    /** Cumul depuis toujours : les soldes se reportent, ils ne se remettent pas a zero. */
    val solde: Long,
    /** Depenses du mois en cours sur cette enveloppe, pour la barre de plafond. */
    val depenseDuMois: Long
) {
    /** Part du plafond encore disponible, entre 0 et 1. 0 si pas de plafond. */
    val partDuPlafond: Float
        get() = if (enveloppe.plafond <= 0) 0f
        else (solde.toFloat() / enveloppe.plafond.toFloat()).coerceIn(0f, 1f)

    val estPlafonnee: Boolean get() = enveloppe.plafond > 0
}

data class CompteAvecSolde(
    @Embedded val compte: Compte,
    val solde: Long
)

class Convertisseurs {
    @TypeConverter fun versTypeCompte(v: String): TypeCompte = TypeCompte.valueOf(v)
    @TypeConverter fun deTypeCompte(v: TypeCompte): String = v.name

    @TypeConverter fun versFamille(v: String): Famille = Famille.valueOf(v)
    @TypeConverter fun deFamille(v: Famille): String = v.name

    @TypeConverter fun versRegle(v: String): RegleAlimentation = RegleAlimentation.valueOf(v)
    @TypeConverter fun deRegle(v: RegleAlimentation): String = v.name

    @TypeConverter fun versTypeOperation(v: String): TypeOperation = TypeOperation.valueOf(v)
    @TypeConverter fun deTypeOperation(v: TypeOperation): String = v.name

    @TypeConverter fun versOrigine(v: String): Origine = Origine.valueOf(v)
    @TypeConverter fun deOrigine(v: Origine): String = v.name
}
