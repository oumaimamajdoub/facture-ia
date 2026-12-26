package fr.factureia.factures;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/**
 * La facture telle qu'elle est rangée dans PostgreSQL.
 * L'API et le contrôle utilisent {@link Facture} : la base peut donc changer sans les modifier.
 */
@Entity
@Table(name = "facture")
class FactureEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String numero;
    private LocalDate dateEmission;
    private String vendeur;
    private String sirenVendeur;
    private String client;
    private String sirenClient;
    private String adresseClient;
    private String categorieOperation;
    private BigDecimal totalHt;
    private BigDecimal totalTva;
    private BigDecimal totalTtc;

    @OneToMany(mappedBy = "facture", cascade = CascadeType.ALL)
    @OrderBy("rang")
    private List<LigneEntity> lignes = new ArrayList<>();

    /** Nécessaire pour Hibernate. */
    protected FactureEntity() {
    }

    FactureEntity(Facture f) {
        this.numero = f.numero();
        this.dateEmission = f.dateEmission();
        this.vendeur = f.vendeur();
        this.sirenVendeur = f.sirenVendeur();
        this.client = f.client();
        this.sirenClient = f.sirenClient();
        this.adresseClient = f.adresseClient();
        this.categorieOperation = f.categorieOperation();
        this.totalHt = f.totalHt();
        this.totalTva = f.totalTva();
        this.totalTtc = f.totalTtc();
        if (f.lignes() != null) {
            for (Facture.Ligne ligne : f.lignes()) {
                lignes.add(new LigneEntity(this, lignes.size(), ligne));
            }
        }
    }

    Facture versFacture() {
        return new Facture(numero, dateEmission, vendeur, sirenVendeur, client, sirenClient, adresseClient,
                categorieOperation, lignes.stream().map(LigneEntity::versLigne).toList(),
                totalHt, totalTva, totalTtc);
    }
}
