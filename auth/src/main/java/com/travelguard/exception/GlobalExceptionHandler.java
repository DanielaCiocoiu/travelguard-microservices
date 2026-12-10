package com.travelguard.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Toate erorile din auth ies ca RFC 7807 (application/problem+json).
 * Extinde varianta servlet de ResponseEntityExceptionHandler, deci și erorile Spring MVC
 * (JSON malformat, Content-Type greșit, metodă nepermisă) au același format, nu cel implicit al lui Boot.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 400: @Valid pe body. Suprascriem metoda din clasa de bază (un @ExceptionHandler propriu
    // pentru aceeași excepție ar intra în conflict cu cel moștenit și contextul nu ar porni).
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

        // constrângeri pe tot obiectul, ex.: @PasswordMatching (password == confirmPassword)
        List<String> globalErrors = ex.getBindingResult().getGlobalErrors().stream()
                .map(ObjectError::getDefaultMessage)
                .toList();
        if (!globalErrors.isEmpty()) {
            problem.setProperty("globalErrors", globalErrors);
        }
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    // 409: username sau email deja înregistrat (conflict cu starea curentă, nu cerere invalidă)
    @ExceptionHandler(UserAlreadyExistsException.class)
    public ProblemDetail handleConflict(UserAlreadyExistsException ex) {
        return problem(HttpStatus.CONFLICT, "User already exists", ex.getMessage());
    }

    // 404: user inexistent la schimbarea rolurilor (endpoint de admin)
    @ExceptionHandler(UserNotFoundException.class)
    public ProblemDetail handleUserNotFound(UserNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "User not found", ex.getMessage());
    }

    // 401: user sau parolă greșite la /auth/signin. Același mesaj în ambele cazuri (fără user enumeration).
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "Authentication failed", "Invalid username or password");
    }

    // 403 rămâne treaba lui Spring Security: @PreAuthorize aruncă din interiorul DispatcherServlet, iar
    // handler-ul general de mai jos ar transforma-o în 500. O aruncăm mai departe, la ExceptionTranslationFilter.
    @ExceptionHandler(AccessDeniedException.class)
    public void rethrowAccessDenied(AccessDeniedException ex) {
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
