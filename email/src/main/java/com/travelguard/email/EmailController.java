package com.travelguard.email;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/apiEmail")
public class EmailController {

    private final EmailService emailService;

    public EmailController(EmailService emailService) {
        this.emailService = emailService;
    }



      @PostMapping("/contact")
    public ResponseEntity<Void> contact(@RequestBody ContactMessage message) {
        emailService.sendContactMessage(message);
        return ResponseEntity.noContent().build();
    }


    // Suspendat: citea o copie H2 din jar-ul policies, nu polițele reale. Revine cu Kafka (Faza 2).
    @PostMapping("/policy-report")
    public ResponseEntity<ProblemDetail> policyReport() {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_IMPLEMENTED,
                "Policy report is suspended until it reads live policy data");
        problem.setTitle("Policy report suspended");
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(problem);
    }
}
