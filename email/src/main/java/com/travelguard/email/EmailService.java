package com.travelguard.email;

import com.travelguard.service.policy.PolicyServiceIml;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    static final String REPORT_FILE_NAME = "policies.xlsx";
    static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final JavaMailSender mailSender;
    private final PolicyServiceIml policyService;
    private final EmailProperties properties;

    public EmailService(JavaMailSender mailSender, PolicyServiceIml policyService, EmailProperties properties) {
        this.mailSender = mailSender;
        this.policyService = policyService;
        this.properties = properties;
    }

    public void sendContactMessage(ContactMessage message) {
        // Mesaj nou la fiecare apel: variabilă locală = thread confinement,
        // nu există stare partajată între cereri, deci nu e nevoie de lock.
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(properties.from());          // From-ul e al nostru (SPF/DKIM), nu al clientului
        mail.setTo(properties.contactTo());
        mail.setReplyTo(message.email());         // răspunsul ajunge la utilizator
        mail.setSubject("Contact form: " + message.name());
        mail.setText(message.text());
        mailSender.send(mail);
        log.info("Contact message forwarded to {}", properties.contactTo());
    }

    public void sendPolicyReport() {

            byte[] excel = policyService.exportExcel().readAllBytes();

        try {
            MimeMessage mime = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, true); // multipart = true
            helper.setFrom(properties.from());
            helper.setTo(properties.reportTo());
            helper.setSubject("TravelGuard - policies report");
            helper.setText("Attached: current policies export.", false);
            helper.addAttachment(REPORT_FILE_NAME, new ByteArrayResource(excel), XLSX_CONTENT_TYPE);
            mailSender.send(mime);
            log.info("Policy report ({} bytes) sent to {}", excel.length, properties.reportTo());
        } catch (MessagingException e) {
            // Unchecked, din ierarhia MailException: o tratează un singur @RestControllerAdvice
            throw new MailPreparationException("Could not build policy report email", e);
        }
    }
}
