package com.securebank.service;

import com.securebank.model.Account;
import com.securebank.model.AccountType;
import com.securebank.model.Transaction;
import com.securebank.model.TransactionType;
import com.securebank.repository.AccountRepository;
import com.securebank.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.util.List;

@Service
public class BankService {

    private static final Logger log = LoggerFactory.getLogger(BankService.class);
    private static final BigDecimal MAX_TRANSACTION = new BigDecimal("1000000.00");

    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final SecureRandom random = new SecureRandom();

    public BankService(AccountRepository accounts, TransactionRepository transactions) {
        this.accounts = accounts;
        this.transactions = transactions;
    }

    // ---------- Queries ----------

    @Transactional(readOnly = true)
    public List<Account> getAllAccounts() {
        return accounts.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Account getAccount(String accountNumber) {
        return accounts.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));
    }

    @Transactional(readOnly = true)
    public List<Transaction> getTransactions(String accountNumber) {
        getAccount(accountNumber); // 404 if the account doesn't exist
        return transactions.findByAccountAccountNumberOrderByCreatedAtDescIdDesc(accountNumber);
    }

    // ---------- Commands ----------

    @Transactional
    public Account openAccount(String holderName, String email, AccountType type, BigDecimal initialDeposit) {
        if (holderName == null || holderName.isBlank()) {
            throw new BankingException("Account holder name is required");
        }
        if (email == null || email.isBlank()) {
            throw new BankingException("Email is required");
        }
        if (type == null) {
            throw new BankingException("Account type is required");
        }

        Account account = accounts.save(
                new Account(generateAccountNumber(), holderName.trim(), email.trim(), type));

        if (initialDeposit != null && initialDeposit.signum() > 0) {
            BigDecimal amount = validateAmount(initialDeposit);
            account.credit(amount);
            transactions.save(new Transaction(account, TransactionType.DEPOSIT, amount, "Initial deposit"));
        }

        log.info("Opened {} account {} for {}", type, account.getAccountNumber(), account.getHolderName());
        return account;
    }

    @Transactional
    public Account deposit(String accountNumber, BigDecimal amount) {
        BigDecimal value = validateAmount(amount);
        Account account = getAccount(accountNumber);
        account.credit(value);
        transactions.save(new Transaction(account, TransactionType.DEPOSIT, value, "Cash deposit"));
        log.info("Deposit {} -> {}", value, accountNumber);
        return account;
    }

    @Transactional
    public Account withdraw(String accountNumber, BigDecimal amount) {
        BigDecimal value = validateAmount(amount);
        Account account = getAccount(accountNumber);
        ensureFunds(account, value);
        account.debit(value);
        transactions.save(new Transaction(account, TransactionType.WITHDRAWAL, value, "Cash withdrawal"));
        log.info("Withdrawal {} <- {}", value, accountNumber);
        return account;
    }

    /** Both legs succeed or both roll back - that's what @Transactional guarantees. */
    @Transactional
    public void transfer(String fromAccountNumber, String toAccountNumber, BigDecimal amount) {
        BigDecimal value = validateAmount(amount);
        if (fromAccountNumber == null || toAccountNumber == null || toAccountNumber.isBlank()) {
            throw new BankingException("Both source and destination accounts are required");
        }
        String target = toAccountNumber.trim();
        if (fromAccountNumber.equals(target)) {
            throw new BankingException("Cannot transfer to the same account");
        }

        Account from = getAccount(fromAccountNumber);
        Account to = getAccount(target);
        ensureFunds(from, value);

        from.debit(value);
        to.credit(value);
        transactions.save(new Transaction(from, TransactionType.TRANSFER_OUT, value, "Transfer to " + target));
        transactions.save(new Transaction(to, TransactionType.TRANSFER_IN, value, "Transfer from " + fromAccountNumber));
        log.info("Transfer {} {} -> {}", value, fromAccountNumber, target);
    }

    // ---------- Helpers ----------

    private BigDecimal validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new BankingException("Amount must be greater than zero");
        }
        if (amount.scale() > 2) {
            throw new BankingException("Amount can have at most 2 decimal places");
        }
        if (amount.compareTo(MAX_TRANSACTION) > 0) {
            throw new BankingException("Amount exceeds the per-transaction limit of " + MAX_TRANSACTION.toPlainString());
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    private void ensureFunds(Account account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(account.getAccountNumber(), account.getBalance(), amount);
        }
    }

    private String generateAccountNumber() {
        String number;
        do {
            number = "SB" + String.format("%010d", random.nextLong(10_000_000_000L));
        } while (accounts.existsByAccountNumber(number));
        return number;
    }
}
