package fr.ynov.catalogue.dto;

import fr.ynov.catalogue.model.Produit;
import fr.ynov.catalogue.model.StatutProduit;

import java.math.BigDecimal;
import java.time.Instant;

public record ProduitResponse(
        Long id,
        String nom,
        String reference,
        BigDecimal prixVente,
        int stock,
        String categorie,
        StatutProduit statut,
        Instant dateCreation) {

    public static ProduitResponse depuis(Produit p) {
        return new ProduitResponse(p.getId(), p.getNom(), p.getReference(), p.getPrixVente(), p.getStock(),
                p.getCategorie(), p.getStatut(), p.getDateCreation());
    }
}
