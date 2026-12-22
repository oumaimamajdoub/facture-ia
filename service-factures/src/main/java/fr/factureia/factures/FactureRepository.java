package fr.factureia.factures;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

import fr.factureia.factures.Facture.Ligne;

/**
 * Stockage en mémoire (version 1) : les factures ajoutées disparaissent au redémarrage.
 * Les entreprises et les numéros SIREN des exemples sont fictifs.
 */
@Repository
public class FactureRepository {

    private final Map<String, Facture> factures = new ConcurrentHashMap<>();

    public FactureRepository() {
        // Facture correcte : 2 x 500 = 1000 HT, TVA 20 % = 200
        ajouter(exemple("F-2026-001", "987654324", "PS", "1000.00", "200.00", "1200.00",
                ligne("Développement web (jour)", "2", "500.00", "20")));
        // SIREN du client absent et TVA fausse
        ajouter(exemple("F-2026-002", null, "PS", "1000.00", "180.00", "1180.00",
                ligne("Audit informatique (jour)", "2", "500.00", "20")));
        // SIREN du client invalide et catégorie absente, deux taux de TVA
        ajouter(exemple("F-2026-003", "111222333", null, "250.00", "31.00", "281.00",
                ligne("Clavier", "4", "30.00", "20"),
                ligne("Livre technique", "5", "26.00", "5.5")));
    }

    public List<Facture> lister() {
        return factures.values().stream().sorted(Comparator.comparing(Facture::numero)).toList();
    }

    public Optional<Facture> trouver(String numero) {
        return Optional.ofNullable(factures.get(numero));
    }

    /** Renvoie false si une facture porte déjà ce numéro. */
    public final boolean ajouter(Facture facture) {
        return factures.putIfAbsent(facture.numero(), facture) == null;
    }

    private static Facture exemple(String numero, String sirenClient, String categorie,
            String ht, String tva, String ttc, Ligne... lignes) {
        return new Facture(numero, LocalDate.of(2026, 12, 1),
                "Exemple Services SARL", "123456782",
                "Client Fictif SAS", sirenClient, "1 rue de l'Exemple, 75000 Paris",
                categorie, List.of(lignes),
                new BigDecimal(ht), new BigDecimal(tva), new BigDecimal(ttc));
    }

    private static Ligne ligne(String designation, String quantite, String prix, String taux) {
        return new Ligne(designation, new BigDecimal(quantite), new BigDecimal(prix), new BigDecimal(taux));
    }
}
