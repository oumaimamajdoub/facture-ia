package fr.factureia.factures;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "ligne_facture")
class LigneEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private FactureEntity facture;

    /** L'ordre de la ligne sur la facture. */
    private int rang;

    private String designation;
    private BigDecimal quantite;
    private BigDecimal prixUnitaireHt;
    private BigDecimal tauxTva;

    /** Nécessaire pour Hibernate. */
    protected LigneEntity() {
    }

    LigneEntity(FactureEntity facture, int rang, Facture.Ligne ligne) {
        this.facture = facture;
        this.rang = rang;
        if (ligne != null) { // une ligne vide reste vide : le contrôle la signalera
            this.designation = ligne.designation();
            this.quantite = ligne.quantite();
            this.prixUnitaireHt = ligne.prixUnitaireHt();
            this.tauxTva = ligne.tauxTva();
        }
    }

    Facture.Ligne versLigne() {
        return new Facture.Ligne(designation, quantite, prixUnitaireHt, tauxTva);
    }
}
