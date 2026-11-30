package com.securebank.service;

/** Business rule broken (bad amount, same-account transfer, ...). Maps to HTTP 400. */
public class BankingException extends RuntimeException {

    public BankingException(String message) {
        super(message);
    }
}
