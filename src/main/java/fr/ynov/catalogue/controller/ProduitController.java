package fr.ynov.catalogue.controller;

import fr.ynov.catalogue.dto.PageResponse;
import fr.ynov.catalogue.dto.ProduitRequest;
import fr.ynov.catalogue.dto.ProduitResponse;
import fr.ynov.catalogue.dto.SortieStockRequest;
import fr.ynov.catalogue.dto.StatistiquesResponse;
import fr.ynov.catalogue.error.ApiException;
import fr.ynov.catalogue.model.Produit;
import fr.ynov.catalogue.model.StatutProduit;
import fr.ynov.catalogue.service.ProduitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/produits")
@Tag(name = "Produits", description = "Catalogue de produits")
public class ProduitController {

    private final ProduitService service;

    public ProduitController(ProduitService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lister les produits (pagine, filtrable)")
    public PageResponse<ProduitResponse> lister(
            @RequestParam(required = false) @Size(max = 60) String categorie,
            @RequestParam(name = "q", required = false) @Size(max = 100) String motCle,
            @RequestParam(required = false) StatutProduit statut,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.depuis(service.rechercher(categorie, motCle, statut, page, size)
                .map(ProduitResponse::depuis));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lire un produit (ETag, If-None-Match)")
    public ResponseEntity<ProduitResponse> lire(@PathVariable Long id, WebRequest requete) {
        Produit p = service.trouver(id);
        String etag = etag(p);
        if (requete.checkNotModified(etag)) {
            return null;
        }
        return ResponseEntity.ok().eTag(etag).body(ProduitResponse.depuis(p));
    }

    @PostMapping
    @Operation(summary = "Creer un produit")
    public ResponseEntity<ProduitResponse> creer(@Valid @RequestBody ProduitRequest cmd) {
        Produit p = service.creer(cmd);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(p.getId()).toUri();
        return ResponseEntity.created(location).eTag(etag(p)).body(ProduitResponse.depuis(p));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Remplacer un produit (If-Match conseille)")
    public ResponseEntity<ProduitResponse> remplacer(@PathVariable Long id,
                                                     @Valid @RequestBody ProduitRequest cmd,
                                                     @RequestHeader(name = HttpHeaders.IF_MATCH, required = false)
                                                     String ifMatch) {
        Produit p = service.remplacer(id, cmd, versionDepuis(ifMatch, id));
        return ResponseEntity.ok().eTag(etag(p)).body(ProduitResponse.depuis(p));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un produit")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/sorties-stock")
    @Operation(summary = "Retirer une quantite du stock")
    public ResponseEntity<ProduitResponse> retirerDuStock(@PathVariable Long id,
                                                          @Valid @RequestBody SortieStockRequest cmd) {
        Produit p = service.retirerDuStock(id, cmd.quantite());
        return ResponseEntity.ok().eTag(etag(p)).body(ProduitResponse.depuis(p));
    }

    @GetMapping("/statistiques")
    @Operation(summary = "Statistiques du catalogue")
    public StatistiquesResponse statistiques() {
        return service.statistiques();
    }

    private static String etag(Produit p) {
        return "\"" + p.getVersion() + "\"";
    }

    private static Long versionDepuis(String ifMatch, Long id) {
        if (ifMatch == null || ifMatch.isBlank() || ifMatch.trim().equals("*")) {
            return null;
        }
        String valeur = ifMatch.trim();
        if (valeur.startsWith("W/")) {
            valeur = valeur.substring(2);
        }
        valeur = valeur.replace("\"", "");
        try {
            return Long.parseLong(valeur);
        } catch (NumberFormatException e) {
            throw ApiException.versionObsolete(id);
        }
    }
}
