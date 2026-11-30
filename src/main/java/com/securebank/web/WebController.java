package com.securebank.web;

import com.securebank.model.Account;
import com.securebank.model.AccountType;
import com.securebank.service.AccountNotFoundException;
import com.securebank.service.BankService;
import com.securebank.service.BankingException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

/** Browser UI (Thymeleaf). Every action redirects back with a success or error message. */
@Controller
public class WebController {

    private final BankService bank;

    public WebController(BankService bank) {
        this.bank = bank;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("accounts", bank.getAllAccounts());
        model.addAttribute("accountTypes", AccountType.values());
        return "index";
    }

    @PostMapping("/accounts")
    public String openAccount(@RequestParam String holderName,
                              @RequestParam String email,
                              @RequestParam AccountType accountType,
                              @RequestParam(required = false) BigDecimal initialDeposit,
                              RedirectAttributes flash) {
        try {
            Account account = bank.openAccount(holderName, email, accountType, initialDeposit);
            flash.addFlashAttribute("success", "Account " + account.getAccountNumber() + " opened successfully");
            return "redirect:/accounts/" + account.getAccountNumber();
        } catch (BankingException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
            return "redirect:/";
        }
    }

    @GetMapping("/accounts/{accountNumber}")
    public String account(@PathVariable String accountNumber, Model model) {
        model.addAttribute("account", bank.getAccount(accountNumber));
        model.addAttribute("transactions", bank.getTransactions(accountNumber));
        return "account";
    }

    @PostMapping("/accounts/{accountNumber}/deposit")
    public String deposit(@PathVariable String accountNumber,
                          @RequestParam(required = false) BigDecimal amount,
                          RedirectAttributes flash) {
        return run(accountNumber, flash, "Deposit successful",
                () -> bank.deposit(accountNumber, amount));
    }

    @PostMapping("/accounts/{accountNumber}/withdraw")
    public String withdraw(@PathVariable String accountNumber,
                           @RequestParam(required = false) BigDecimal amount,
                           RedirectAttributes flash) {
        return run(accountNumber, flash, "Withdrawal successful",
                () -> bank.withdraw(accountNumber, amount));
    }

    @PostMapping("/accounts/{accountNumber}/transfer")
    public String transfer(@PathVariable String accountNumber,
                           @RequestParam(required = false) String toAccount,
                           @RequestParam(required = false) BigDecimal amount,
                           RedirectAttributes flash) {
        return run(accountNumber, flash, "Transfer successful",
                () -> bank.transfer(accountNumber, toAccount, amount));
    }

    /** Unknown account typed in the URL -> back to the home page with a message. */
    @ExceptionHandler(AccountNotFoundException.class)
    public String accountNotFound(AccountNotFoundException ex, RedirectAttributes flash) {
        flash.addFlashAttribute("error", ex.getMessage());
        return "redirect:/";
    }

    private String run(String accountNumber, RedirectAttributes flash, String successMessage, Runnable action) {
        try {
            action.run();
            flash.addFlashAttribute("success", successMessage);
        } catch (BankingException ex) {
            // includes "destination account not found" - user stays on the source account page
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/accounts/" + accountNumber;
    }
}
