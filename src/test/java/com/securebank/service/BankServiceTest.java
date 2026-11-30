package com.securebank.service;

import com.securebank.model.Account;
import com.securebank.model.AccountType;
import com.securebank.model.Transaction;
import com.securebank.model.TransactionType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "app.seed-demo-data=false")
@Transactional // each test rolls back, so tests don't affect each other
class BankServiceTest {

    @Autowired
    private BankService bank;

    @Test
    void openAccountWithInitialDepositRecordsBalanceAndTransaction() {
        Account acc = bank.openAccount("Test User", "test@example.com", AccountType.SAVINGS, new BigDecimal("1000.00"));

        assertThat(acc.getAccountNumber()).startsWith("SB").hasSize(12);
        assertThat(acc.getBalance()).isEqualByComparingTo("1000.00");

        List<Transaction> txs = bank.getTransactions(acc.getAccountNumber());
        assertThat(txs).hasSize(1);
        assertThat(txs.get(0).getType()).isEqualTo(TransactionType.DEPOSIT);
    }

    @Test
    void depositIncreasesBalance() {
        Account acc = newAccount("500.00");

        bank.deposit(acc.getAccountNumber(), new BigDecimal("250.50"));

        assertThat(bank.getAccount(acc.getAccountNumber()).getBalance()).isEqualByComparingTo("750.50");
    }

    @Test
    void withdrawDecreasesBalance() {
        Account acc = newAccount("500.00");

        bank.withdraw(acc.getAccountNumber(), new BigDecimal("200.00"));

        assertThat(bank.getAccount(acc.getAccountNumber()).getBalance()).isEqualByComparingTo("300.00");
    }

    @Test
    void withdrawMoreThanBalanceIsRejected() {
        Account acc = newAccount("100.00");

        assertThatThrownBy(() -> bank.withdraw(acc.getAccountNumber(), new BigDecimal("100.01")))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(bank.getAccount(acc.getAccountNumber()).getBalance()).isEqualByComparingTo("100.00");
    }

    @Test
    void transferMovesMoneyAndRecordsBothSides() {
        Account from = newAccount("1000.00");
        Account to = newAccount("0");

        bank.transfer(from.getAccountNumber(), to.getAccountNumber(), new BigDecimal("400.00"));

        assertThat(bank.getAccount(from.getAccountNumber()).getBalance()).isEqualByComparingTo("600.00");
        assertThat(bank.getAccount(to.getAccountNumber()).getBalance()).isEqualByComparingTo("400.00");
        assertThat(bank.getTransactions(from.getAccountNumber()).get(0).getType()).isEqualTo(TransactionType.TRANSFER_OUT);
        assertThat(bank.getTransactions(to.getAccountNumber()).get(0).getType()).isEqualTo(TransactionType.TRANSFER_IN);
    }

    @Test
    void transferToSameAccountIsRejected() {
        Account acc = newAccount("1000.00");

        assertThatThrownBy(() -> bank.transfer(acc.getAccountNumber(), acc.getAccountNumber(), BigDecimal.TEN))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("same account");
    }

    @Test
    void transferToUnknownAccountIsRejected() {
        Account acc = newAccount("1000.00");

        assertThatThrownBy(() -> bank.transfer(acc.getAccountNumber(), "SB9999999999", BigDecimal.TEN))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void zeroOrNegativeAmountsAreRejected() {
        Account acc = newAccount("100.00");

        assertThatThrownBy(() -> bank.deposit(acc.getAccountNumber(), BigDecimal.ZERO))
                .isInstanceOf(BankingException.class);
        assertThatThrownBy(() -> bank.deposit(acc.getAccountNumber(), new BigDecimal("-5")))
                .isInstanceOf(BankingException.class);
        assertThatThrownBy(() -> bank.deposit(acc.getAccountNumber(), new BigDecimal("1.005")))
                .isInstanceOf(BankingException.class);
    }

    private Account newAccount(String initialDeposit) {
        return bank.openAccount("User", "user@example.com", AccountType.SAVINGS, new BigDecimal(initialDeposit));
    }
}
