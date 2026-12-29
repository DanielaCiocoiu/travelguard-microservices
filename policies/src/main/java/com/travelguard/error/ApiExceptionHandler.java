package com.travelguard.error;

import com.travelguard.error.person.AccountLinkConflictException;
import com.travelguard.error.person.PersonAgeException;
import com.travelguard.error.person.PersonHasPoliciesException;
import com.travelguard.error.person.PersonNotFoundException;
import com.travelguard.error.policy.PolicyNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Singurul handler de erori din policies: toate erorile ies ca RFC 7807 (application/problem+json).
 *
 * Extinde varianta SERVLET de ResponseEntityExceptionHandler (policies e Spring MVC), deci și erorile
 * Spring MVC (JSON malformat, Content-Type greșit, metodă nepermisă, @Valid) au același format.
 *
 * Regula pentru client: status + mesaj de domeniu. Detaliile tehnice (SQL, constrângeri, stack trace)
 * merg doar în log.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    // 404: resursa cerută nu există
    @ExceptionHandler({PersonNotFoundException.class, PolicyNotFoundException.class})
    public ProblemDetail handleNotFound(RuntimeException ex) {
        return problem(HttpStatus.NOT_FOUND, "Resource not found", ex.getMessage());
    }

    // 409: cererea e corectă, dar intră în conflict cu starea curentă (persoana are polițe)
    @ExceptionHandler(PersonHasPoliciesException.class)
    public ProblemDetail handlePersonHasPolicies(PersonHasPoliciesException ex) {
        ProblemDetail problem = problem(HttpStatus.CONFLICT, "Person has policies", ex.getMessage());
        problem.setProperty("policyCount", ex.getPolicyCount());
        return problem;
    }

    // 409: legătura cont <-> dosar ar încălca regula "un cont, un dosar"
    @ExceptionHandler(AccountLinkConflictException.class)
    public ProblemDetail handleAccountLinkConflict(AccountLinkConflictException ex) {
        return problem(HttpStatus.CONFLICT, "Account link conflict", ex.getMessage());
    }

    // 422: cererea e validă ca format, dar regula de business o refuză (vârsta clientului)
    @ExceptionHandler(PersonAgeException.class)
    public ProblemDetail handlePersonAge(PersonAgeException ex) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "Person not eligible", ex.getMessage());
    }

    // 409, plasă de siguranță: constrângere încălcată în DB (ex.: o poliță creată între verificare și delete).
    // Mesajul excepției conține SQL-ul și numele constrângerii -> doar în log, niciodată la client.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Data integrity violation", ex);
        return problem(HttpStatus.CONFLICT, "Conflict",
                "The request conflicts with the current state of the data");
    }

    // 400, plasă de siguranță: Bean Validation pe entitate la persist (ex.: PUT fără @Valid)
    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (ConstraintViolation<?> v : ex.getConstraintViolations()) {
            errors.putIfAbsent(v.getPropertyPath().toString(), v.getMessage());
        }
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Validation failed", "Invalid request content");
        problem.setProperty("errors", errors);
        return problem;
    }

    // 400: @Valid pe body. Suprascriem metoda din clasa de bază (nu un @ExceptionHandler propriu,
    // care ar intra în conflict cu cel moștenit) și adăugăm câmp -> mesaj.
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fe.getField(), fe.getDefaultMessage());
        }
        ProblemDetail problem = ex.getBody();
        problem.setTitle("Validation failed");
        problem.setProperty("errors", errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    // Excepțiile de securitate NU se tratează aici: @PreAuthorize le aruncă din controller, iar handler-ul
    // general de mai jos le-ar transforma în 500. Le aruncăm mai departe, la ExceptionTranslationFilter (401/403).
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    public void rethrowSecurityException(RuntimeException ex) {
        throw ex;
    }

    // 500: orice altceva. Stack trace-ul în log, mesaj generic la client.
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error", "An unexpected error occurred");
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
