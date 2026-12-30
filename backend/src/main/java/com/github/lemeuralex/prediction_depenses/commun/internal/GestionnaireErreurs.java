package com.github.lemeuralex.prediction_depenses.commun.internal;

import com.github.lemeuralex.prediction_depenses.commun.RessourceIntrouvableException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class GestionnaireErreurs extends ResponseEntityExceptionHandler {

    private record ErreurChamp(String champ, String message) {

        static ErreurChamp from(FieldError erreur) {
            return new ErreurChamp(erreur.getField(), erreur.getDefaultMessage());
        }

        static Stream<ErreurChamp> from(ParameterValidationResult resultat) {
            String champ = resultat.getMethodParameter().getParameterName();
            return resultat.getResolvableErrors().stream()
                    .map(erreur -> new ErreurChamp(champ, erreur.getDefaultMessage()));
        }
    }

    @ExceptionHandler
    ProblemDetail gererRessourceIntrouvable(RessourceIntrouvableException exception) {
        log.debug("{} : {}", exception.getTitre(), exception.getDetail());

        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getDetail());
        probleme.setTitle(exception.getTitre());
        return probleme;
    }

    /** Ligne refusée par la base : le message SQL contient les valeurs saisies, il ne sort ni en réponse ni en log. */
    @ExceptionHandler
    ProblemDetail gererConflitDonnees(DataIntegrityViolationException exception) {
        ConstraintViolationException violation = chercherCause(exception, ConstraintViolationException.class);
        SQLException erreurSql = chercherCause(exception, SQLException.class);
        // Pas de nom pour une valeur trop longue ou hors limites : le SQLState suffit à identifier la cause
        String contrainte = violation == null ? null : violation.getConstraintName();
        String etatSql = erreurSql == null ? null : erreurSql.getSQLState();
        log.warn(
                "Données refusées par la base, contrainte : {}, SQLState : {}",
                Objects.requireNonNullElse(contrainte, "inconnue"),
                Objects.requireNonNullElse(etatSql, "inconnu"));

        ProblemDetail probleme = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        probleme.setTitle("Conflit avec les données existantes");
        return probleme;
    }

    @ExceptionHandler
    ProblemDetail gererErreurInattendue(Exception exception) {
        // Copie sans message : celui de l'exception ou de ses causes peut contenir des données saisies
        log.error("Erreur interne", ExceptionSansMessage.from(exception));

        // Aucun détail : le message de l'exception peut révéler des informations techniques
        ProblemDetail probleme = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        probleme.setTitle("Erreur interne");
        return probleme;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<ErreurChamp> erreurs = exception.getBindingResult().getFieldErrors().stream()
                .map(ErreurChamp::from)
                .toList();
        // Champs uniquement : les valeurs saisies ne doivent pas finir dans les logs
        log.debug(
                "Requête invalide, champs en erreur : {}",
                erreurs.stream().map(ErreurChamp::champ).toList());

        ProblemDetail probleme = exception.getBody();
        probleme.setProperty("erreurs", erreurs);
        return handleExceptionInternal(exception, probleme, headers, status, request);
    }

    /** Contrainte non respectée sur un paramètre de controller, et non sur le corps de la requête. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        List<ErreurChamp> erreurs = exception.getParameterValidationResults().stream()
                .flatMap(ErreurChamp::from)
                .toList();
        log.debug(
                "Requête invalide, paramètres en erreur : {}",
                erreurs.stream().map(ErreurChamp::champ).toList());

        ProblemDetail probleme = exception.getBody();
        probleme.setProperty("erreurs", erreurs);
        return handleExceptionInternal(exception, probleme, headers, status, request);
    }

    /** Paramètre de requête obligatoire absent. */
    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        log.debug("Requête invalide, paramètre absent : {}", exception.getParameterName());

        ProblemDetail probleme = exception.getBody();
        probleme.setProperty(
                "erreurs", List.of(new ErreurChamp(exception.getParameterName(), "paramètre obligatoire")));
        return handleExceptionInternal(exception, probleme, headers, status, request);
    }

    /** Paramètre d'URL impossible à convertir dans le type attendu. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ResponseEntity<Object> reponse = super.handleTypeMismatch(exception, headers, status, request);

        if (exception instanceof MethodArgumentTypeMismatchException parametre
                && reponse != null
                && reponse.getBody() instanceof ProblemDetail probleme) {
            log.debug("Requête invalide, paramètre illisible : {}", parametre.getName());
            probleme.setProperty("erreurs", List.of(new ErreurChamp(parametre.getName(), "valeur illisible")));
        }
        return reponse;
    }

    /** Première cause du type demandé, ou null. */
    private static <T extends Throwable> T chercherCause(Throwable exception, Class<T> type) {
        // Une chaîne de causes peut boucler
        Set<Throwable> dejaVues = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable cause = exception.getCause(); cause != null && dejaVues.add(cause); cause = cause.getCause()) {
            if (type.isInstance(cause)) {
                return type.cast(cause);
            }
        }
        return null;
    }
}
