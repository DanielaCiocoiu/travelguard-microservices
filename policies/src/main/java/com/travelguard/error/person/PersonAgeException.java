package com.travelguard.error.person;

/** Persoana există, dar vârsta ei nu permite emiterea unei polițe. */
public class PersonAgeException extends RuntimeException {

    public PersonAgeException(String message) {
        super(message);
    }
}
