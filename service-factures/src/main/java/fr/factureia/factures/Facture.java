package fr.factureia.factures;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Une facture telle qu'elle est reçue : les totaux sont ceux écrits sur la facture,
 * ils peuvent donc être faux. C'est ControleFacture qui les vérifie.
 *
 * @param categorieOperation LB (livraison de biens), PS (prestation de services) ou LBPS (les deux)
 */
public record Facture(
        String numero,
        LocalDate dateEmission,
        String vendeur,
        String sirenVendeur,
        String client,
        String sirenClient,
        String adresseClient,
        String categorieOperation,
        List<Ligne> lignes,
        BigDecimal totalHt,
        BigDecimal totalTva,
        BigDecimal totalTtc) {

    public record Ligne(
            String designation,
            BigDecimal quantite,
            BigDecimal prixUnitaireHt,
            BigDecimal tauxTva) {
    }
}
