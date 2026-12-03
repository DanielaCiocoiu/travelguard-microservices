package com.travelguard.error.person;

public class PersonWrongAgeException extends RuntimeException {

    public PersonWrongAgeException(String s) {
        super("Wrong age");
    }
}
