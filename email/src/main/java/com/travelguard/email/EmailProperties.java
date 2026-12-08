package com.travelguard.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Adresele folosite de serviciul de email, citite din app.mail.*.
 *
 * @param from      expeditorul tuturor mesajelor (controlat de noi, nu de client)
 * @param contactTo cine primește mesajele din formularul de contact
 * @param reportTo  cine primește raportul Excel cu polițe
 */
@ConfigurationProperties(prefix = "app.mail")
public record EmailProperties(String from, String contactTo, String reportTo) {
}
