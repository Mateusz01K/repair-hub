package com.repairhub.common;

/** A workshop rule is not met yet, e.g. closing an order without a final cost (HTTP 422). */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
