package com.travelguard.error.person;

// 409: contul e deja legat de alt dosar sau dosarul e deja legat de un cont.
public class AccountLinkConflictException extends RuntimeException {
    public AccountLinkConflictException(String message) {
        super(message);
    }
}
