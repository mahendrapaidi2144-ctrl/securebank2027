package com.securebank.service;

import java.math.BigDecimal;

/** Maps to HTTP 422. */
public class InsufficientFundsException extends BankingException {

    public InsufficientFundsException(String accountNumber, BigDecimal balance, BigDecimal requested) {
        super("Insufficient funds in " + accountNumber
                + ": balance " + balance.toPlainString()
                + ", requested " + requested.toPlainString());
    }
}
