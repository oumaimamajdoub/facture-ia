package fr.factureia.factures;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

import fr.factureia.factures.Facture.Ligne;
import fr.factureia.factures.ResultatControle.Anomalie;

/**
 * Règles de contrôle. Tous les calculs sont faits ici, jamais par l'IA :
 * un modèle de langage peut se tromper dans une addition, pas ce code.
 */
@Service
public class ControleFacture {

    private static final BigDecimal CENT = new BigDecimal("100");
    private static final Set<String> CATEGORIES = Set.of("LB", "PS", "LBPS");
    /** Taux de TVA de France métropolitaine. */
    private static final List<BigDecimal> TAUX_TVA = List.of(
            new BigDecimal("20"), new BigDecimal("10"), new BigDecimal("5.5"),
            new BigDecimal("2.1"), BigDecimal.ZERO);

    public ResultatControle controler(Facture f) {
        List<Anomalie> anomalies = new ArrayList<>();

        controlerMentions(f, anomalies);
        controlerLignesEtTotaux(f, anomalies);

        return new ResultatControle(f.numero(), anomalies.isEmpty(), List.copyOf(anomalies));
    }

    private void controlerMentions(Facture f, List<Anomalie> anomalies) {
        obligatoire(f.dateEmission(), "DATE_MANQUANTE", "La date d'émission est absente.", anomalies);
        obligatoire(f.vendeur(), "VENDEUR_MANQUANT", "Le nom du vendeur est absent.", anomalies);
        obligatoire(f.client(), "CLIENT_MANQUANT", "Le nom du client est absent.", anomalies);
        obligatoire(f.adresseClient(), "ADRESSE_CLIENT_MANQUANTE", "L'adresse du client est absente.", anomalies);
        controlerSiren(f.sirenVendeur(), "VENDEUR", "du vendeur", anomalies);
        controlerSiren(f.sirenClient(), "CLIENT", "du client", anomalies);

        if (vide(f.categorieOperation())) {
            ajouter(anomalies, "CATEGORIE_MANQUANTE",
                    "La catégorie de l'opération est absente (LB, PS ou LBPS).", null);
        } else if (!CATEGORIES.contains(f.categorieOperation())) {
            ajouter(anomalies, "CATEGORIE_INVALIDE",
                    "La catégorie « " + f.categorieOperation() + " » n'existe pas (LB, PS ou LBPS).", null);
        }
    }

    private void controlerSiren(String siren, String code, String qui, List<Anomalie> anomalies) {
        if (vide(siren)) {
            ajouter(anomalies, "SIREN_" + code + "_MANQUANT", "Le numéro SIREN " + qui + " est absent.", null);
        } else if (!sirenValide(siren)) {
            ajouter(anomalies, "SIREN_" + code + "_INVALIDE",
                    "Le numéro SIREN " + qui + " (" + siren + ") est invalide.", null);
        }
    }

    private void controlerLignesEtTotaux(Facture f, List<Anomalie> anomalies) {
        if (f.lignes() == null || f.lignes().isEmpty()) {
            ajouter(anomalies, "LIGNES_MANQUANTES", "La facture ne contient aucune ligne.", null);
            return;
        }

        // La TVA se calcule taux par taux : on additionne d'abord le HT de chaque taux.
        Map<BigDecimal, BigDecimal> htParTaux = new TreeMap<>();
        BigDecimal ht = BigDecimal.ZERO;
        for (Ligne ligne : f.lignes()) {
            if (ligne == null || vide(ligne.designation()) || ligne.quantite() == null
                    || ligne.prixUnitaireHt() == null || ligne.tauxTva() == null) {
                ajouter(anomalies, "LIGNE_INCOMPLETE",
                        "Une ligne est incomplète : les totaux ne peuvent pas être vérifiés.", null);
                return;
            }
            if (TAUX_TVA.stream().noneMatch(t -> t.compareTo(ligne.tauxTva()) == 0)) {
                ajouter(anomalies, "TAUX_TVA_INVALIDE", "Le taux de TVA " + ligne.tauxTva().toPlainString()
                        + " % (" + ligne.designation() + ") n'existe pas en France métropolitaine.", null);
            }
            BigDecimal montant = arrondir(ligne.quantite().multiply(ligne.prixUnitaireHt()));
            ht = ht.add(montant);
            htParTaux.merge(ligne.tauxTva(), montant, BigDecimal::add);
        }

        BigDecimal tva = BigDecimal.ZERO;
        for (Map.Entry<BigDecimal, BigDecimal> e : htParTaux.entrySet()) {
            tva = tva.add(arrondir(e.getValue().multiply(e.getKey()).divide(CENT)));
        }

        comparer(f.totalHt(), ht, "TOTAL_HT", "Le total HT", anomalies);
        comparer(f.totalTva(), tva, "TOTAL_TVA", "Le total de TVA", anomalies);
        comparer(f.totalTtc(), ht.add(tva), "TOTAL_TTC", "Le total TTC", anomalies);
    }

    private void comparer(BigDecimal lu, BigDecimal attendu, String code, String nom, List<Anomalie> anomalies) {
        String valeur = arrondir(attendu).toPlainString();
        if (lu == null) {
            ajouter(anomalies, code + "_MANQUANT", nom + " est absent.", valeur);
        } else if (lu.compareTo(attendu) != 0) {
            ajouter(anomalies, code + "_FAUX",
                    nom + " indiqué est " + lu.toPlainString() + " € au lieu de " + valeur + " €.", valeur);
        }
    }

    /** Un SIREN a 9 chiffres et respecte la clé de Luhn. */
    static boolean sirenValide(String siren) {
        if (!siren.matches("[0-9]{9}")) {
            return false;
        }
        int somme = 0;
        for (int i = 0; i < 9; i++) {
            int chiffre = siren.charAt(i) - '0';
            if (i % 2 == 1) {
                chiffre *= 2;
                if (chiffre > 9) {
                    chiffre -= 9;
                }
            }
            somme += chiffre;
        }
        return somme % 10 == 0;
    }

    private static BigDecimal arrondir(BigDecimal montant) {
        return montant.setScale(2, RoundingMode.HALF_UP);
    }

    private static boolean vide(String texte) {
        return texte == null || texte.isBlank();
    }

    private static void obligatoire(Object valeur, String code, String message, List<Anomalie> anomalies) {
        if (valeur == null || valeur instanceof String s && s.isBlank()) {
            ajouter(anomalies, code, message, null);
        }
    }

    private static void ajouter(List<Anomalie> anomalies, String code, String message, String attendu) {
        anomalies.add(new Anomalie(code, message, attendu));
    }
}
