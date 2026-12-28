package com.github.lemeuralex.prediction_depenses.commun;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GestionnaireErreurs extends ResponseEntityExceptionHandler {

    private record ErreurChamp(String champ, String message) {

        static ErreurChamp from(FieldError erreur) {
            // categorieCoherente est une règle interne : le client ne connaît que le champ categorie
            String champ = "categorieCoherente".equals(erreur.getField()) ? "categorie" : erreur.getField();
            return new ErreurChamp(champ, erreur.getDefaultMessage());
        }
    }

    @ExceptionHandler
    ProblemDetail gererRessourceIntrouvable(RessourceIntrouvableException exception) {
        log.debug("{} : {}", exception.getTitre(), exception.getDetail());

        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getDetail());
        probleme.setTitle(exception.getTitre());
        return probleme;
    }

    @ExceptionHandler
    ProblemDetail gererErreurInattendue(Exception exception) {
        log.error("Erreur interne", exception);

        // Aucun détail : le message de l'exception peut révéler des informations techniques
        ProblemDetail probleme = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        probleme.setTitle("Erreur interne");
        return probleme;
    }

    @Override

    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<ErreurChamp> erreurs = exception.getBindingResult().getFieldErrors().stream()
                .map(ErreurChamp::from)
                .toList();
        // Champs uniquement : les valeurs saisies ne doivent pas finir dans les logs
        log.debug("Requête invalide, champs en erreur : {}", erreurs.stream().map(ErreurChamp::champ).toList());

        ProblemDetail probleme = exception.getBody();
        probleme.setProperty("erreurs", erreurs);
        return handleExceptionInternal(exception, probleme, headers, status, request);
    }
}
