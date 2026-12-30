package fr.factureia.factures;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

/** Enregistre et contrôle chaque facture dès qu'elle arrive dans Kafka. */
@Component
public class FacturesRecuesListener {

    private static final Logger log = LoggerFactory.getLogger(FacturesRecuesListener.class);

    private final FactureService factures;
    private final ControleFacture controle;
    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;

    public FacturesRecuesListener(FactureService factures, ControleFacture controle,
            KafkaTemplate<String, String> kafka, JsonMapper json) {
        this.factures = factures;
        this.controle = controle;
        this.kafka = kafka;
        this.json = json;
    }

    /**
     * Kafka peut livrer deux fois le même message, par exemple après une panne.
     * La deuxième fois, la facture est déjà en base : on ne l'enregistre pas de nouveau,
     * mais on republie son résultat, au cas où il n'aurait pas pu partir la première fois.
     */
    @KafkaListener(topics = KafkaConfig.RECUES)
    public void recevoir(String message) {
        Facture recue = json.readValue(message, Facture.class);
        if (recue == null || recue.numero() == null || recue.numero().isBlank()) {
            throw new IllegalArgumentException("Facture reçue sans numéro");
        }

        String numero = recue.numero();
        boolean nouvelle = factures.ajouter(recue);

        ResultatControle resultat = controle.controler(factures.trouver(numero).orElseThrow());
        // join() attend la confirmation de Kafka : sans elle, le message sera traité à nouveau.
        kafka.send(KafkaConfig.CONTROLEES, numero, json.writeValueAsString(resultat)).join();

        log.info("Facture {} {} : {} anomalie(s)", numero, nouvelle ? "enregistrée" : "déjà connue",
                resultat.anomalies().size());
    }
}
