package com.securebank.web;

import com.securebank.service.BankService;
import com.securebank.web.dto.ApiDtos.AccountResponse;
import com.securebank.web.dto.ApiDtos.AmountRequest;
import com.securebank.web.dto.ApiDtos.OpenAccountRequest;
import com.securebank.web.dto.ApiDtos.TransactionResponse;
import com.securebank.web.dto.ApiDtos.TransferRequest;
import com.securebank.web.dto.ApiDtos.TransferResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API - handy for curl / Postman demos and for smoke tests in the pipeline.
 */
@RestController
@RequestMapping("/api")
public class AccountApiController {

    private final BankService bank;

    public AccountApiController(BankService bank) {
        this.bank = bank;
    }

    @GetMapping("/accounts")
    public List<AccountResponse> listAccounts() {
        return bank.getAllAccounts().stream().map(AccountResponse::from).toList();
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse openAccount(@Valid @RequestBody OpenAccountRequest req) {
        return AccountResponse.from(
                bank.openAccount(req.holderName(), req.email(), req.accountType(), req.initialDeposit()));
    }

    @GetMapping("/accounts/{accountNumber}")
    public AccountResponse getAccount(@PathVariable String accountNumber) {
        return AccountResponse.from(bank.getAccount(accountNumber));
    }

    @GetMapping("/accounts/{accountNumber}/transactions")
    public List<TransactionResponse> transactions(@PathVariable String accountNumber) {
        return bank.getTransactions(accountNumber).stream().map(TransactionResponse::from).toList();
    }

    @PostMapping("/accounts/{accountNumber}/deposit")
    public AccountResponse deposit(@PathVariable String accountNumber, @Valid @RequestBody AmountRequest req) {
        return AccountResponse.from(bank.deposit(accountNumber, req.amount()));
    }

    @PostMapping("/accounts/{accountNumber}/withdraw")
    public AccountResponse withdraw(@PathVariable String accountNumber, @Valid @RequestBody AmountRequest req) {
        return AccountResponse.from(bank.withdraw(accountNumber, req.amount()));
    }

    @PostMapping("/transfers")
    public TransferResponse transfer(@Valid @RequestBody TransferRequest req) {
        bank.transfer(req.fromAccount(), req.toAccount(), req.amount());
        return new TransferResponse(req.fromAccount(), req.toAccount(), req.amount(), "COMPLETED");
    }
}
