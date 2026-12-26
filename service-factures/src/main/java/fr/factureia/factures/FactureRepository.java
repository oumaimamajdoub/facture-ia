package fr.factureia.factures;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data écrit les requêtes SQL à partir du nom des méthodes. */
interface FactureRepository extends JpaRepository<FactureEntity, Long> {

    // EntityGraph charge les lignes dans la même requête,
    // au lieu d'une requête de plus par facture (problème « N+1 »).
    @EntityGraph(attributePaths = "lignes")
    List<FactureEntity> findAllByOrderByNumero();

    @EntityGraph(attributePaths = "lignes")
    Optional<FactureEntity> findByNumero(String numero);

    boolean existsByNumero(String numero);
}
