package bf.alex.argent.data

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Une operation accompagnee des noms a afficher. */
data class OperationAffichee(
    @Embedded val operation: Operation,
    val nomEnveloppeSource: String?,
    val nomEnveloppeDest: String?,
    val nomCompteSource: String?,
    val nomCompteDest: String?
)

@Dao
interface EnveloppeDao {

    @Query("SELECT * FROM enveloppe ORDER BY ordre")
    fun toutes(): Flow<List<Enveloppe>>

    @Query("SELECT * FROM enveloppe ORDER BY ordre")
    suspend fun toutesUneFois(): List<Enveloppe>

    /**
     * Les soldes ne sont jamais stockes : ils sont recalcules a chaque lecture
     * comme la somme de ce qui est arrive moins la somme de ce qui est parti.
     */
    @Query(
        """
        SELECT e.*,
          COALESCE((SELECT SUM(o.montant) FROM operation o WHERE o.enveloppeDestId = e.id), 0)
            - COALESCE((SELECT SUM(o.montant) FROM operation o WHERE o.enveloppeSourceId = e.id), 0) AS solde,
          COALESCE((SELECT SUM(o.montant) FROM operation o
                    WHERE o.enveloppeSourceId = e.id
                      AND o.type = 'DEPENSE'
                      AND o.date >= :debutDuMois), 0) AS depenseDuMois
        FROM enveloppe e
        ORDER BY e.ordre
        """
    )
    fun avecSoldes(debutDuMois: Long): Flow<List<EnveloppeAvecSolde>>

    @Query(
        """
        SELECT e.*,
          COALESCE((SELECT SUM(o.montant) FROM operation o WHERE o.enveloppeDestId = e.id), 0)
            - COALESCE((SELECT SUM(o.montant) FROM operation o WHERE o.enveloppeSourceId = e.id), 0) AS solde,
          COALESCE((SELECT SUM(o.montant) FROM operation o
                    WHERE o.enveloppeSourceId = e.id
                      AND o.type = 'DEPENSE'
                      AND o.date >= :debutDuMois), 0) AS depenseDuMois
        FROM enveloppe e
        WHERE e.id = :id
        """
    )
    fun avecSolde(id: Long, debutDuMois: Long): Flow<EnveloppeAvecSolde?>

    @Query(
        """
        SELECT COALESCE((SELECT SUM(o.montant) FROM operation o WHERE o.enveloppeDestId = :id), 0)
             - COALESCE((SELECT SUM(o.montant) FROM operation o WHERE o.enveloppeSourceId = :id), 0)
        """
    )
    suspend fun soldeUneFois(id: Long): Long

    @Query("SELECT * FROM enveloppe WHERE id = :id")
    suspend fun parId(id: Long): Enveloppe?

    @Query("SELECT * FROM enveloppe WHERE famille = 'RELIQUAT' ORDER BY ordre LIMIT 1")
    suspend fun reliquat(): Enveloppe?

    @Query("SELECT COUNT(*) FROM enveloppe WHERE famille = 'QUOTIDIENNE'")
    fun nombreQuotidiennes(): Flow<Int>

    @Query("SELECT COUNT(*) FROM enveloppe")
    suspend fun nombre(): Int

    @Insert
    suspend fun inserer(enveloppe: Enveloppe): Long

    @Insert
    suspend fun insererPlusieurs(enveloppes: List<Enveloppe>)

    @Update
    suspend fun maj(enveloppe: Enveloppe)
}

@Dao
interface CompteDao {

    @Query("SELECT * FROM compte WHERE actif = 1 ORDER BY id")
    fun tous(): Flow<List<Compte>>

    @Query(
        """
        SELECT c.*,
          COALESCE((SELECT SUM(o.montant) FROM operation o WHERE o.compteDestId = c.id), 0)
            - COALESCE((SELECT SUM(o.montant) FROM operation o WHERE o.compteSourceId = c.id), 0) AS solde
        FROM compte c
        WHERE c.actif = 1
        ORDER BY c.id
        """
    )
    fun avecSoldes(): Flow<List<CompteAvecSolde>>

    @Query("SELECT * FROM compte WHERE id = :id")
    suspend fun parId(id: Long): Compte?

    @Query("SELECT * FROM compte WHERE type = :type LIMIT 1")
    suspend fun parType(type: TypeCompte): Compte?

    @Query("SELECT COUNT(*) FROM compte")
    suspend fun nombre(): Int

    @Insert
    suspend fun insererPlusieurs(comptes: List<Compte>)
}

@Dao
interface OperationDao {

    @Insert
    suspend fun inserer(operation: Operation): Long

    @Insert
    suspend fun insererPlusieurs(operations: List<Operation>)

    @Update
    suspend fun maj(operation: Operation)

    @Query("SELECT * FROM operation WHERE id = :id")
    suspend fun parId(id: Long): Operation?

    @Query(
        """
        SELECT o.*,
          es.nom AS nomEnveloppeSource,
          ed.nom AS nomEnveloppeDest,
          cs.nom AS nomCompteSource,
          cd.nom AS nomCompteDest
        FROM operation o
        LEFT JOIN enveloppe es ON es.id = o.enveloppeSourceId
        LEFT JOIN enveloppe ed ON ed.id = o.enveloppeDestId
        LEFT JOIN compte cs ON cs.id = o.compteSourceId
        LEFT JOIN compte cd ON cd.id = o.compteDestId
        ORDER BY o.date DESC, o.id DESC
        LIMIT :limite
        """
    )
    fun dernieres(limite: Int): Flow<List<OperationAffichee>>

    @Query(
        """
        SELECT o.*,
          es.nom AS nomEnveloppeSource,
          ed.nom AS nomEnveloppeDest,
          cs.nom AS nomCompteSource,
          cd.nom AS nomCompteDest
        FROM operation o
        LEFT JOIN enveloppe es ON es.id = o.enveloppeSourceId
        LEFT JOIN enveloppe ed ON ed.id = o.enveloppeDestId
        LEFT JOIN compte cs ON cs.id = o.compteSourceId
        LEFT JOIN compte cd ON cd.id = o.compteDestId
        WHERE o.enveloppeSourceId = :enveloppeId OR o.enveloppeDestId = :enveloppeId
        ORDER BY o.date DESC, o.id DESC
        """
    )
    fun pourEnveloppe(enveloppeId: Long): Flow<List<OperationAffichee>>

    @Query("SELECT COUNT(*) FROM operation WHERE aClasser = 1")
    fun nombreAClasser(): Flow<Int>

    @Query("SELECT * FROM operation WHERE aClasser = 1 ORDER BY date DESC")
    fun aClasser(): Flow<List<Operation>>

    /** Total des comptes : doit toujours egaler le total des enveloppes. */
    @Query(
        """
        SELECT COALESCE(SUM(CASE WHEN compteDestId IS NOT NULL THEN montant ELSE 0 END), 0)
             - COALESCE(SUM(CASE WHEN compteSourceId IS NOT NULL THEN montant ELSE 0 END), 0)
        FROM operation
        """
    )
    suspend fun totalComptes(): Long

    @Query(
        """
        SELECT COALESCE(SUM(CASE WHEN enveloppeDestId IS NOT NULL THEN montant ELSE 0 END), 0)
             - COALESCE(SUM(CASE WHEN enveloppeSourceId IS NOT NULL THEN montant ELSE 0 END), 0)
        FROM operation
        """
    )
    suspend fun totalEnveloppes(): Long
}

@Dao
interface ObjectifDao {

    @Query("SELECT * FROM objectif ORDER BY id LIMIT 1")
    fun principal(): Flow<Objectif?>

    @Query("SELECT * FROM objectif ORDER BY id LIMIT 1")
    suspend fun principalUneFois(): Objectif?

    @Query("SELECT COUNT(*) FROM objectif")
    suspend fun nombre(): Int

    @Insert
    suspend fun inserer(objectif: Objectif): Long

    @Update
    suspend fun maj(objectif: Objectif)
}
