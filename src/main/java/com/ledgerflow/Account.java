package com.ledgerflow;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A small in-memory bank account used to learn the core money rules before
 * introducing Spring Boot and a database.
 *
 * <p>This class is not thread-safe and is not intended for production use.
 */
public class Account {

    private final String accountNumber;
    private final String accountHolder;
    private BigDecimal balance = BigDecimal.ZERO.setScale(2);
    private final List<Transaction> transactions = new ArrayList<>();

    public Account(String accountNumber, String accountHolder) {
        this.accountNumber = requireText(accountNumber, "accountNumber");
        this.accountHolder = requireText(accountHolder, "accountHolder");
    }

    public void deposit(BigDecimal amount) {
        BigDecimal validAmount = requirePositiveMoney(amount);
        balance = balance.add(validAmount);
        transactions.add(new Transaction(Instant.now(), "DEPOSIT", validAmount,
                balance, null));
    }

    public void withdraw(BigDecimal amount) {
        BigDecimal validAmount = requirePositiveMoney(amount);
        if (balance.compareTo(validAmount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }

        balance = balance.subtract(validAmount);
        transactions.add(new Transaction(Instant.now(), "WITHDRAWAL", validAmount,
                balance, null));
    }

    /** Transfers money only after all validation succeeds, so a rejected transfer changes neither account. */
    public void transferTo(Account recipient, BigDecimal amount) {
        Objects.requireNonNull(recipient, "recipient must not be null");
        if (recipient == this) {
            throw new IllegalArgumentException("An account cannot transfer to itself");
        }

        BigDecimal validAmount = requirePositiveMoney(amount);
        if (balance.compareTo(validAmount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }

        // Both accounts are changed only after validation has completed.
        balance = balance.subtract(validAmount);
        recipient.balance = recipient.balance.add(validAmount);

        Instant occurredAt = Instant.now();
        transactions.add(new Transaction(occurredAt, "TRANSFER_OUT", validAmount,
                balance, recipient.accountNumber));
        recipient.transactions.add(new Transaction(occurredAt, "TRANSFER_IN", validAmount,
                recipient.balance, accountNumber));
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getAccountHolder() {
        return accountHolder;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public List<Transaction> getTransactions() {
        return List.copyOf(transactions);
    }

    private static BigDecimal requirePositiveMoney(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount must not be null");
        BigDecimal normalized;
        try {
            normalized = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Amount cannot have more than two decimal places", exception);
        }
        if (normalized.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        return normalized;
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }

    public record Transaction(
            Instant occurredAt,
            String type,
            BigDecimal amount,
            BigDecimal resultingBalance,
            String counterpartyAccountNumber) {
    }
}
