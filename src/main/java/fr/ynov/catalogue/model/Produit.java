package fr.ynov.catalogue.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
public class Produit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nom;

    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prixVente;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prixAchat;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false, length = 60)
    private String categorie;

    @Column(nullable = false, updatable = false)
    private Instant dateCreation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutProduit statut;

    @Version
    private long version;

    protected Produit() {
    }

    public Produit(String nom, String reference, BigDecimal prixVente, BigDecimal prixAchat, int stock,
                   String categorie, StatutProduit statut) {
        this.nom = nom;
        this.reference = reference;
        this.prixVente = prixVente;
        this.prixAchat = prixAchat;
        this.stock = stock;
        this.categorie = categorie;
        this.statut = statut;
    }

    @PrePersist
    void avantCreation() {
        if (dateCreation == null) {
            dateCreation = Instant.now();
        }
    }

    public void retirerDuStock(int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantite doit etre positive");
        }
        if (quantite > stock) {
            throw new IllegalStateException("Stock insuffisant");
        }
        stock -= quantite;
        if (stock == 0 && statut == StatutProduit.EN_VENTE) {
            statut = StatutProduit.EPUISE;
        }
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public BigDecimal getPrixVente() {
        return prixVente;
    }

    public void setPrixVente(BigDecimal prixVente) {
        this.prixVente = prixVente;
    }

    public BigDecimal getPrixAchat() {
        return prixAchat;
    }

    public void setPrixAchat(BigDecimal prixAchat) {
        this.prixAchat = prixAchat;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public String getCategorie() {
        return categorie;
    }

    public void setCategorie(String categorie) {
        this.categorie = categorie;
    }

    public Instant getDateCreation() {
        return dateCreation;
    }

    public StatutProduit getStatut() {
        return statut;
    }

    public void setStatut(StatutProduit statut) {
        this.statut = statut;
    }

    public long getVersion() {
        return version;
    }
}
