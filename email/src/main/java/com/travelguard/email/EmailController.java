package com.travelguard.email;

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

    @PostMapping("/policy-report")
    public ResponseEntity<Void> policyReport() {
        emailService.sendPolicyReport();
        return ResponseEntity.noContent().build();
    }
}
