package com.travelguard.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mail.MailException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Erorile de mail pentru EmailController, ca RFC 7807.
 *
 * De ce @Order + assignableTypes: email are jar-ul policies pe classpath, în același pachet rădăcină
 * (com.travelguard), deci component scan-ul încarcă și ApiExceptionHandler din policies, care are
 * @ExceptionHandler(Exception.class). Între advice-uri Spring NU alege handler-ul cel mai specific:
 * parcurge advice-urile în ordine și folosește primul care are orice handler potrivit. Fără @Order,
 * o MailException putea ajunge la catch-all-ul din policies (500) în loc de 503.
 * Fix-ul de fond (email fără jar-ul policies) e separat, în „Mai târziu”.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = EmailController.class)
public class EmailExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(EmailExceptionHandler.class);

    // 503: serverul SMTP nu răspunde / refuză mesajul. E o dependență externă căzută, nu o eroare a clientului.
    // Detaliile (host, port, răspunsul SMTP) doar în log.
    @ExceptionHandler(MailException.class)
    public ProblemDetail handleMail(MailException ex) {
        log.error("Mail sending failed", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Email could not be sent, please try again later");
        problem.setTitle("Email service unavailable");
        return problem;
    }
}
