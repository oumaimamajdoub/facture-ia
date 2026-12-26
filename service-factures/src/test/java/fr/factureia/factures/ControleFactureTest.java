package fr.factureia.factures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.factureia.factures.ResultatControle.Anomalie;

class ControleFactureTest {

    private final ControleFacture controle = new ControleFacture();

    private static List<String> codes(ResultatControle resultat) {
        return resultat.anomalies().stream().map(Anomalie::code).toList();
    }

    @Test
    void factureCorrecteEstConforme() {
        ResultatControle resultat = controle.controler(Exemples.correcte());
        assertTrue(resultat.conforme());
        assertEquals(List.of(), resultat.anomalies());
    }

    @Test
    void detecteSirenManquantEtTvaFausse() {
        ResultatControle resultat = controle.controler(Exemples.sansSirenEtTvaFausse());
        assertFalse(resultat.conforme());
        assertEquals(List.of("SIREN_CLIENT_MANQUANT", "TOTAL_TVA_FAUX", "TOTAL_TTC_FAUX"), codes(resultat));
        assertEquals("200.00", resultat.anomalies().get(1).valeurAttendue());
        assertEquals("1200.00", resultat.anomalies().get(2).valeurAttendue());
    }

    @Test
    void calculeLaTvaTauxParTaux() {
        // HT : 120 a 20 % (24,00) + 130 a 5,5 % (7,15) = 31,15 de TVA
        ResultatControle resultat = controle.controler(Exemples.deuxTauxDeTva());
        assertEquals(List.of("SIREN_CLIENT_INVALIDE", "CATEGORIE_MANQUANTE", "TOTAL_TVA_FAUX", "TOTAL_TTC_FAUX"),
                codes(resultat));
        assertEquals("31.15", resultat.anomalies().get(2).valeurAttendue());
    }

    @Test
    void factureVideNeProvoquePasErreur() {
        ResultatControle resultat = controle.controler(Exemples.vide("X"));
        assertFalse(resultat.conforme());
        assertTrue(codes(resultat).contains("LIGNES_MANQUANTES"));
    }

    @Test
    void verifieLaCleDuSiren() {
        assertTrue(ControleFacture.sirenValide("123456782"));
        assertFalse(ControleFacture.sirenValide("123456789"));
        assertFalse(ControleFacture.sirenValide("12345"));
    }
}
