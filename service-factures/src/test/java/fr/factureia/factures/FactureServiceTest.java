package fr.factureia.factures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;

import fr.factureia.factures.ResultatControle.Anomalie;

/**
 * Teste la base avec un vrai PostgreSQL, lancé dans Docker le temps des tests.
 * Sans Docker (par exemple pendant la construction de l'image), ces tests sont ignorés.
 */
@SpringBootTest
@Import(ConteneursDeTest.class)
@Testcontainers(disabledWithoutDocker = true)
class FactureServiceTest {

    @Autowired
    private FactureService factures;

    @Autowired
    private ControleFacture controle;

    @Test
    void lesExemplesSontDansLaBase() {
        List<String> numeros = factures.lister().stream().map(Facture::numero).toList();
        assertTrue(numeros.containsAll(List.of("F-2026-001", "F-2026-002", "F-2026-003")));

        ResultatControle resultat = controle.controler(factures.trouver("F-2026-003").orElseThrow());
        assertEquals(List.of("SIREN_CLIENT_INVALIDE", "CATEGORIE_MANQUANTE", "TOTAL_TVA_FAUX", "TOTAL_TTC_FAUX"),
                resultat.anomalies().stream().map(Anomalie::code).toList());
    }

    @Test
    void relitExactementLaFactureEnregistree() {
        // Même ordre des lignes et mêmes montants, sans arrondi.
        assertTrue(factures.ajouter(Exemples.deuxTauxDeTva()));
        assertEquals(Exemples.deuxTauxDeTva(), factures.trouver("T-003").orElseThrow());
    }

    @Test
    void refuseUnNumeroDejaUtilise() {
        assertTrue(factures.ajouter(Exemples.correcte()));
        assertFalse(factures.ajouter(Exemples.correcte()));
    }

    @Test
    void enregistreUneFactureIncomplete() {
        assertTrue(factures.ajouter(Exemples.vide("T-VIDE")));
        assertFalse(controle.controler(factures.trouver("T-VIDE").orElseThrow()).conforme());
    }

    @Test
    void factureInconnue() {
        assertTrue(factures.trouver("INCONNUE").isEmpty());
    }
}
