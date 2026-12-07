package fr.ynov.catalogue.repository;

import fr.ynov.catalogue.model.Produit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;

public interface ProduitRepository extends JpaRepository<Produit, Long>, JpaSpecificationExecutor<Produit> {

    boolean existsByReference(String reference);

    boolean existsByReferenceAndIdNot(String reference, Long id);

    @Query("select coalesce(sum(p.prixAchat * p.stock), 0) from Produit p")
    BigDecimal valeurStockAuPrixAchat();
}
