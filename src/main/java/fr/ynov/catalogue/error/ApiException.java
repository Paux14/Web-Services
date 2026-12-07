package fr.ynov.catalogue.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

import java.net.URI;
import java.util.Map;

public class ApiException extends ErrorResponseException {

    private static final String BASE_TYPE = "https://api.ynov.fr/problems/";

    private ApiException(HttpStatus status, String type, String titre, String detail, Map<String, Object> proprietes) {
        super(status, construire(status, type, titre, detail, proprietes), null);
    }

    private static ProblemDetail construire(HttpStatus status, String type, String titre, String detail,
                                            Map<String, Object> proprietes) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create(BASE_TYPE + type));
        pd.setTitle(titre);
        proprietes.forEach(pd::setProperty);
        return pd;
    }

    public static ApiException produitIntrouvable(Long id) {
        return new ApiException(HttpStatus.NOT_FOUND, "produit-introuvable", "Produit introuvable",
                "Aucun produit avec l'identifiant " + id, Map.of("produitId", id));
    }

    public static ApiException referenceDejaUtilisee(String reference) {
        return new ApiException(HttpStatus.CONFLICT, "reference-deja-utilisee", "Reference deja utilisee",
                "Un produit utilise deja la reference " + reference, Map.of("reference", reference));
    }

    public static ApiException stockInsuffisant(Long id, int disponible, int demande) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "stock-insuffisant", "Stock insuffisant",
                "Seulement " + disponible + " unite(s) disponible(s), " + demande + " demandee(s)",
                Map.of("produitId", id, "disponible", disponible, "demande", demande));
    }

    public static ApiException produitNonVendable(Long id) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "produit-retire", "Produit retire du catalogue",
                "Le produit " + id + " est retire du catalogue", Map.of("produitId", id));
    }

    public static ApiException versionObsolete(Long id) {
        return new ApiException(HttpStatus.PRECONDITION_FAILED, "version-obsolete", "Version obsolete",
                "Le produit " + id + " a ete modifie depuis votre lecture ; relisez-le avant de le modifier",
                Map.of("produitId", id));
    }
}
