package com.travelguard.email;

import com.travelguard.EmailApplication;
import com.travelguard.error.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.mail.MailSendException;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * @WebMvcTest încarcă toate @ControllerAdvice de pe classpath, deci și ApiExceptionHandler din jar-ul policies:
 * testul dovedește că MailException ajunge la handler-ul din email (503), nu la catch-all-ul din policies (500).
 * Filtrele de securitate sunt oprite: aici se testează doar maparea erorilor.
 *
 * @ContextConfiguration explicit: pe classpath sunt două @SpringBootConfiguration (EmailApplication și
 * PoliciesApplication din jar), iar căutarea automată a lui Spring Boot refuză să aleagă.
 */
@WebMvcTest(EmailController.class)
@ContextConfiguration(classes = EmailApplication.class)
@AutoConfigureMockMvc(addFilters = false)
class EmailExceptionHandlerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    EmailService emailService;

    @Autowired
    ApplicationContext context;

    @Test
    void policiesCatchAllAdvice_isLoadedInEmail_throughComponentScan() {
        // dovada pentru ipoteză: component scan-ul pe com.travelguard aduce advice-ul global din jar-ul policies
        assertThat(context.getBeansOfType(ApiExceptionHandler.class)).hasSize(1);
    }

    @Test
    void smtpFailure_returns503_withoutSmtpDetails() throws Exception {
        willThrow(new MailSendException("Mail server connection failed; localhost:1025 refused"))
                .given(emailService).sendContactMessage(any());

        mvc.perform(post("/apiEmail/contact").contentType(APPLICATION_JSON)
                        .content("{\"name\":\"Irina\",\"email\":\"irina@example.com\",\"text\":\"Hi\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Email could not be sent, please try again later"));
    }
}
