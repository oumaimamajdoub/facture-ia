package fr.factureia.factures;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import fr.factureia.factures.Facture.Ligne;

/** Des factures pour les tests, sans passer par la base. */
final class Exemples {

    private Exemples() {
    }

    static Facture correcte() {
        return facture("T-001", "987654324", "PS", "1000.00", "200.00", "1200.00",
                ligne("Développement web (jour)", "2", "500.00", "20"));
    }

    static Facture sansSirenEtTvaFausse() {
        return sansSirenEtTvaFausse("T-002");
    }

    static Facture sansSirenEtTvaFausse(String numero) {
        return facture(numero, null, "PS", "1000.00", "180.00", "1180.00",
                ligne("Audit informatique (jour)", "2", "500.00", "20"));
    }

    static Facture deuxTauxDeTva() {
        return facture("T-003", "111222333", null, "250.00", "31.00", "281.00",
                ligne("Clavier", "4", "30.00", "20"),
                ligne("Livre technique", "5", "26.00", "5.5"));
    }

    static Facture vide(String numero) {
        return new Facture(numero, null, null, null, null, null, null, null, null, null, null, null);
    }

    private static Facture facture(String numero, String sirenClient, String categorie,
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
