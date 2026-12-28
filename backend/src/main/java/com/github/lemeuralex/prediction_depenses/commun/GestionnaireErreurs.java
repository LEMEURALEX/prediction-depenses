package com.github.lemeuralex.prediction_depenses.commun;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GestionnaireErreurs extends ResponseEntityExceptionHandler {

    @ExceptionHandler
    ProblemDetail gererRessourceIntrouvable(RessourceIntrouvableException exception) {
        log.debug("{} : {}", exception.getTitre(), exception.getDetail());

        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getDetail());
        probleme.setTitle(exception.getTitre());
        return probleme;
    }
}
