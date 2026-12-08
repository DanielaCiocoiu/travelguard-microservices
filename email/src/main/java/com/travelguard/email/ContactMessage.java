package com.travelguard.email;

/**
 * Mesaj din formularul de contact.
 * email = adresa utilizatorului; ajunge în Reply-To, niciodată în From.
 */
public record ContactMessage(String name, String email, String text) {
}
