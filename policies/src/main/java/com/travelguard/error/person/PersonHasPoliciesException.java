package com.travelguard.error.person;

/** Ștergerea unei persoane care are polițe: polițele sunt înregistrări reglementate, nu se șterg în lanț. */
public class PersonHasPoliciesException extends RuntimeException {

    private final int policyCount;

    public PersonHasPoliciesException(int personId, int policyCount) {
        super("Person " + personId + " has " + policyCount + " policies and cannot be deleted");
        this.policyCount = policyCount;
    }

    public int getPolicyCount() {
        return policyCount;
    }
}
