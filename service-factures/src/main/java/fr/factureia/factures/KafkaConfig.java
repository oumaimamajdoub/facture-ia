package fr.factureia.factures;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import tools.jackson.core.JacksonException;

/** Les files de messages (« topics ») et la règle à suivre quand un message pose problème. */
@Configuration
public class KafkaConfig {

    /** Les factures envoyées par d'autres logiciels, en JSON. */
    public static final String RECUES = "factures-recues";
    /** Le résultat du contrôle de chaque facture. */
    public static final String CONTROLEES = "factures-controlees";
    /** Les messages impossibles à traiter, mis de côté pour être regardés plus tard. */
    public static final String EN_ERREUR = "factures-en-erreur";

    @Bean
    NewTopic facturesRecues() {
        return TopicBuilder.name(RECUES).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic facturesControlees() {
        return TopicBuilder.name(CONTROLEES).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic facturesEnErreur() {
        return TopicBuilder.name(EN_ERREUR).partitions(1).replicas(1).build();
    }

    /**
     * En cas d'erreur (base arrêtée, par exemple), on réessaie 5 fois, toutes les 2 secondes.
     * Ensuite, le message part dans « factures-en-erreur » pour ne pas bloquer les suivants.
     * Un message illisible y part tout de suite : réessayer ne le rendrait pas lisible.
     */
    @Bean
    DefaultErrorHandler gestionErreurs(KafkaTemplate<?, ?> kafka) {
        DeadLetterPublishingRecoverer miseDeCote = new DeadLetterPublishingRecoverer(kafka,
                (message, erreur) -> new TopicPartition(EN_ERREUR, 0));
        DefaultErrorHandler gestion = new DefaultErrorHandler(miseDeCote, new FixedBackOff(2000L, 5L));
        gestion.addNotRetryableExceptions(JacksonException.class, IllegalArgumentException.class);
        return gestion;
    }
}
