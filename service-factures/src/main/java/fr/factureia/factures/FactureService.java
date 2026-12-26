package fr.factureia.factures;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/** Fait le lien entre l'API, qui utilise Facture, et la base, qui utilise FactureEntity. */
@Service
public class FactureService {

    private final FactureRepository repository;

    FactureService(FactureRepository repository) {
        this.repository = repository;
    }

    public List<Facture> lister() {
        return repository.findAllByOrderByNumero().stream().map(FactureEntity::versFacture).toList();
    }

    public Optional<Facture> trouver(String numero) {
        return repository.findByNumero(numero).map(FactureEntity::versFacture);
    }

    /** Renvoie false si une facture porte déjà ce numéro. */
    public boolean ajouter(Facture facture) {
        if (repository.existsByNumero(facture.numero())) {
            return false;
        }
        try {
            repository.saveAndFlush(new FactureEntity(facture));
            return true;
        } catch (DataIntegrityViolationException e) {
            // Deux demandes au même instant : la contrainte « unique » de la base a refusé la seconde.
            if (repository.existsByNumero(facture.numero())) {
                return false;
            }
            throw e;
        }
    }
}
