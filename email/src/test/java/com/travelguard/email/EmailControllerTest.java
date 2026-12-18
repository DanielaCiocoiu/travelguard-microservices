package com.travelguard.email;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class EmailControllerTest {

    @Mock
    private EmailService emailService;

    @Test
    void policyReport_isSuspended_andSendsNothing() {
        ResponseEntity<ProblemDetail> response = new EmailController(emailService).policyReport();


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_IMPLEMENTED);
        assertThat(response.getBody().getDetail()).contains("suspended");
        // statusul singur nu exclude un raport trimis înainte de return
        verifyNoInteractions(emailService);
    }
}

