package fr.factureia.factures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.junit.jupiter.Testcontainers;

import tools.jackson.databind.json.JsonMapper;

/** Envoie de vrais messages dans Kafka et attend le résultat. Ignoré si Docker n'est pas démarré. */
@SpringBootTest
@Import(ConteneursDeTest.class)
@Testcontainers(disabledWithoutDocker = true)
class FacturesRecuesListenerTest {

    @Autowired
    private KafkaTemplate<String, String> kafka;

    @Autowired
    private ConsumerFactory<String, String> lecteurs;

    @Autowired
    private FactureService factures;

    @Autowired
    private JsonMapper json;

    @Test
    void uneFactureRecueEstEnregistreeEtControlee() {
        envoyer(json.writeValueAsString(Exemples.sansSirenEtTvaFausse("K-001")));

        String message = attendre(KafkaConfig.CONTROLEES, 1, m -> "K-001".equals(m.key())).getFirst();
        ResultatControle resultat = json.readValue(message, ResultatControle.class);
        assertEquals(List.of("SIREN_CLIENT_MANQUANT", "TOTAL_TVA_FAUX", "TOTAL_TTC_FAUX"),
                resultat.anomalies().stream().map(ResultatControle.Anomalie::code).toList());
        assertEquals(Exemples.sansSirenEtTvaFausse("K-001"), factures.trouver("K-001").orElseThrow());
    }

    @Test
    void unMessageRecuDeuxFoisNeCreePasDeDoublon() {
        String message = json.writeValueAsString(Exemples.sansSirenEtTvaFausse("K-002"));
        envoyer(message);
        envoyer(message);

        assertEquals(2, attendre(KafkaConfig.CONTROLEES, 2, m -> "K-002".equals(m.key())).size());
        assertEquals(1, factures.lister().stream().filter(f -> f.numero().equals("K-002")).count());
    }

    @Test
    void unMessageIllisibleEstMisDeCoteSansBloquerLesSuivants() {
        envoyer("ceci n'est pas une facture");
        envoyer("{}");
        envoyer(json.writeValueAsString(Exemples.sansSirenEtTvaFausse("K-003")));

        assertEquals(List.of("ceci n'est pas une facture", "{}"), attendre(KafkaConfig.EN_ERREUR, 2, m -> true));
        assertEquals(1, attendre(KafkaConfig.CONTROLEES, 1, m -> "K-003".equals(m.key())).size());
    }

    /** Même clé pour tous les messages : ils arrivent dans la même partition, donc dans l'ordre. */
    private void envoyer(String message) {
        kafka.send(KafkaConfig.RECUES, "test", message).join();
    }

    /** Lit le topic depuis le début jusqu'à trouver le nombre de messages voulu. */
    private List<String> attendre(String topic, int nombre, Predicate<ConsumerRecord<String, String>> filtre) {
        List<String> trouves = new ArrayList<>();
        Instant fin = Instant.now().plusSeconds(30);
        try (Consumer<String, String> lecteur = lecteurs.createConsumer("test-" + System.nanoTime(), null)) {
            lecteur.subscribe(List.of(topic));
            while (trouves.size() < nombre && Instant.now().isBefore(fin)) {
                for (ConsumerRecord<String, String> message : lecteur.poll(Duration.ofMillis(500))) {
                    if (filtre.test(message)) {
                        trouves.add(message.value());
                    }
                }
            }
        }
        assertTrue(trouves.size() >= nombre, "Seulement " + trouves.size() + " message(s) dans " + topic);
        return trouves;
    }
}
