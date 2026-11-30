package com.securebank.web.dto;

import com.securebank.model.Account;
import com.securebank.model.AccountType;
import com.securebank.model.Transaction;
import com.securebank.model.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Request / response bodies for the REST API (kept in one file for easy reading). */
public final class ApiDtos {

    private ApiDtos() {
    }

    public record OpenAccountRequest(
            @NotBlank @Size(max = 100) String holderName,
            @NotBlank @Email @Size(max = 150) String email,
            @NotNull AccountType accountType,
            @DecimalMin(value = "0.00") BigDecimal initialDeposit) {
    }

    public record AmountRequest(
            @NotNull @DecimalMin(value = "0.01") BigDecimal amount) {
    }

    public record TransferRequest(
            @NotBlank String fromAccount,
            @NotBlank String toAccount,
            @NotNull @DecimalMin(value = "0.01") BigDecimal amount) {
    }

    public record AccountResponse(
            String accountNumber,
            String holderName,
            String email,
            AccountType accountType,
            BigDecimal balance,
            LocalDateTime createdAt) {

        public static AccountResponse from(Account a) {
            return new AccountResponse(a.getAccountNumber(), a.getHolderName(), a.getEmail(),
                    a.getAccountType(), a.getBalance(), a.getCreatedAt());
        }
    }

    public record TransactionResponse(
            Long id,
            TransactionType type,
            BigDecimal amount,
            BigDecimal balanceAfter,
            String description,
            LocalDateTime createdAt) {

        public static TransactionResponse from(Transaction t) {
            return new TransactionResponse(t.getId(), t.getType(), t.getAmount(),
                    t.getBalanceAfter(), t.getDescription(), t.getCreatedAt());
        }
    }

    public record TransferResponse(String fromAccount, String toAccount, BigDecimal amount, String status) {
    }
}
