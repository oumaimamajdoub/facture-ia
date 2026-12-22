package fr.factureia.factures;

import java.util.List;

public record ResultatControle(String numero, boolean conforme, List<Anomalie> anomalies) {

    /** valeurAttendue est null quand le contrôle ne peut pas deviner la bonne valeur. */
    public record Anomalie(String code, String message, String valeurAttendue) {
    }
}
