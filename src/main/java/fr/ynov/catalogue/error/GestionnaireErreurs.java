package fr.ynov.catalogue.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;

@RestControllerAdvice
public class GestionnaireErreurs extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GestionnaireErreurs.class);

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail modificationConcurrente(OptimisticLockingFailureException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "La ressource a ete modifiee en meme temps par une autre requete ; reessayez");
        pd.setType(URI.create("https://api.ynov.fr/problems/modification-concurrente"));
        pd.setTitle("Modification concurrente");
        return pd;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail violationIntegrite(DataIntegrityViolationException e) {
        LOG.warn("Violation de contrainte en base", e);
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "La requete entre en conflit avec l'etat actuel des donnees");
        pd.setTitle("Conflit");
        return pd;
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inattendue(Exception e) {
        LOG.error("Erreur inattendue", e);
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Une erreur interne est survenue");
        pd.setTitle("Erreur interne");
        return pd;
    }
}
