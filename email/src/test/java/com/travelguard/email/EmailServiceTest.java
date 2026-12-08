package com.travelguard.email;

import com.travelguard.service.policy.PolicyServiceIml;
import jakarta.mail.BodyPart;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.io.ByteArrayInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test, fără context Spring: EmailService are doar dependențe prin constructor. */
@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    private static final EmailProperties PROPS =
            new EmailProperties("no-reply@test.local", "support@test.local", "reports@test.local");

    @Mock
    private JavaMailSender mailSender;
    @Mock
    private PolicyServiceIml policyService;

    private EmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new EmailService(mailSender, policyService, PROPS);
    }

    @Test
    void contactMessage_usesOurFromAndPutsUserInReplyTo() {
        emailService.sendContactMessage(new ContactMessage("Ana", "ana@client.com", "Hello"));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage sent = captor.getValue();

        assertThat(sent.getFrom()).isEqualTo("no-reply@test.local");   // nu adresa clientului
        assertThat(sent.getReplyTo()).isEqualTo("ana@client.com");
        assertThat(sent.getTo()).containsExactly("support@test.local");
        assertThat(sent.getSubject()).contains("Ana");
        assertThat(sent.getText()).isEqualTo("Hello");
    }

    @Test
    void contactMessage_eachCallBuildsItsOwnMessage() {
        emailService.sendContactMessage(new ContactMessage("Ana", "ana@client.com", "first"));
        emailService.sendContactMessage(new ContactMessage("Bob", "bob@client.com", "second"));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, org.mockito.Mockito.times(2)).send(captor.capture());

        // Cu vechiul @Bean singleton ar fi fost aceeași instanță, cu starea ultimului apel.
        assertThat(captor.getAllValues().get(0)).isNotSameAs(captor.getAllValues().get(1));
        assertThat(captor.getAllValues().get(0).getText()).isEqualTo("first");
    }

    @Test
    void policyReport_attachesRealExcelBytes() throws Exception {
        byte[] excel = {0x50, 0x4B, 0x03, 0x04, 1, 2, 3}; // început de zip (xlsx)
        when(policyService.exportExcel()).thenReturn(new ByteArrayInputStream(excel));
        MimeMessage mime = new MimeMessage((Session) null);
        when(mailSender.createMimeMessage()).thenReturn(mime);

        emailService.sendPolicyReport();

        verify(mailSender).send(mime);
        assertThat(mime.getFrom()[0].toString()).isEqualTo("no-reply@test.local");
        assertThat(mime.getRecipients(Message.RecipientType.TO)[0].toString()).isEqualTo("reports@test.local");

        BodyPart attachment = findPart((Multipart) mime.getContent(), EmailService.REPORT_FILE_NAME);
        assertThat(attachment).as("attachment " + EmailService.REPORT_FILE_NAME).isNotNull();
        assertThat(attachment.getDataHandler().getContentType()).isEqualTo(EmailService.XLSX_CONTENT_TYPE);
        assertThat(attachment.getInputStream().readAllBytes()).isEqualTo(excel);
    }

    /** MimeMessageHelper(multipart=true) pune atașamentele într-un multipart imbricat. */
    private static BodyPart findPart(Multipart multipart, String fileName) throws Exception {
        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart part = multipart.getBodyPart(i);
            if (fileName.equals(part.getFileName())) {
                return part;
            }
            if (part.getContent() instanceof Multipart nested) {
                BodyPart found = findPart(nested, fileName);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
