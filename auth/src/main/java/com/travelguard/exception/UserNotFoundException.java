package com.travelguard.exception;

/**
 * Userul cerut de un endpoint de administrare nu există (404).
 * Nu folosim UsernameNotFoundException: e o AuthenticationException, adică o excepție de login.
 * Dacă handler-ul de 404 ar lipsi, ar ajunge în handler-ul de 401 ("Invalid username or password").
 */
public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String message) {
        super(message);
    }
}
