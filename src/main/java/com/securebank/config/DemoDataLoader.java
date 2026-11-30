package com.securebank.config;

import com.securebank.model.AccountType;
import com.securebank.repository.AccountRepository;
import com.securebank.service.BankService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Creates two demo accounts on an empty database so there's something to show right after deploy. */
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DemoDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final AccountRepository accounts;
    private final BankService bank;

    public DemoDataLoader(AccountRepository accounts, BankService bank) {
        this.accounts = accounts;
        this.bank = bank;
    }

    @Override
    public void run(String... args) {
        if (accounts.count() > 0) {
            return;
        }
        bank.openAccount("Ravi Kumar", "ravi.kumar@example.com", AccountType.SAVINGS, new BigDecimal("25000.00"));
        bank.openAccount("Anitha Reddy", "anitha.reddy@example.com", AccountType.CURRENT, new BigDecimal("50000.00"));
        log.info("Demo data loaded: 2 accounts");
    }
}
