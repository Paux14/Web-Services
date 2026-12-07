package fr.ynov.catalogue.service;

import fr.ynov.catalogue.dto.ProduitRequest;
import fr.ynov.catalogue.dto.StatistiquesResponse;
import fr.ynov.catalogue.error.ApiException;
import fr.ynov.catalogue.model.Produit;
import fr.ynov.catalogue.model.StatutProduit;
import fr.ynov.catalogue.repository.ProduitRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProduitService {

    private final ProduitRepository repository;

    public ProduitService(ProduitRepository repository) {
        this.repository = repository;
    }

    public Page<Produit> rechercher(String categorie, String motCle, StatutProduit statut, int page, int taille) {
        Specification<Produit> spec = (root, query, cb) -> cb.conjunction();
        if (categorie != null && !categorie.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("categorie"), categorie));
        }
        if (motCle != null && !motCle.isBlank()) {
            String motif = "%" + echapperLike(motCle.toLowerCase()) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("nom")), motif, '\\'));
        }
        if (statut != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("statut"), statut));
        }
        return repository.findAll(spec, PageRequest.of(page, taille, Sort.by("id")));
    }

    public Produit trouver(Long id) {
        return repository.findById(id).orElseThrow(() -> ApiException.produitIntrouvable(id));
    }

    @Transactional
    public Produit creer(ProduitRequest cmd) {
        if (repository.existsByReference(cmd.reference())) {
            throw ApiException.referenceDejaUtilisee(cmd.reference());
        }
        Produit p = new Produit(cmd.nom(), cmd.reference(), cmd.prixVente(), cmd.prixAchat(), cmd.stock(),
                cmd.categorie(), cmd.statut());
        return repository.save(p);
    }

    @Transactional
    public Produit remplacer(Long id, ProduitRequest cmd, Long versionAttendue) {
        Produit p = trouver(id);
        if (versionAttendue != null && versionAttendue != p.getVersion()) {
            throw ApiException.versionObsolete(id);
        }
        if (repository.existsByReferenceAndIdNot(cmd.reference(), id)) {
            throw ApiException.referenceDejaUtilisee(cmd.reference());
        }
        p.setNom(cmd.nom());
        p.setReference(cmd.reference());
        p.setPrixVente(cmd.prixVente());
        p.setPrixAchat(cmd.prixAchat());
        p.setStock(cmd.stock());
        p.setCategorie(cmd.categorie());
        p.setStatut(cmd.statut());
        return repository.saveAndFlush(p);
    }

    @Transactional
    public void supprimer(Long id) {
        repository.delete(trouver(id));
    }

    @Transactional
    public Produit retirerDuStock(Long id, int quantite) {
        Produit p = trouver(id);
        if (p.getStatut() == StatutProduit.RETIRE) {
            throw ApiException.produitNonVendable(id);
        }
        if (quantite > p.getStock()) {
            throw ApiException.stockInsuffisant(id, p.getStock(), quantite);
        }
        p.retirerDuStock(quantite);
        return repository.saveAndFlush(p);
    }

    public StatistiquesResponse statistiques() {
        return new StatistiquesResponse(repository.count(), repository.valeurStockAuPrixAchat());
    }

    private static String echapperLike(String valeur) {
        return valeur.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
