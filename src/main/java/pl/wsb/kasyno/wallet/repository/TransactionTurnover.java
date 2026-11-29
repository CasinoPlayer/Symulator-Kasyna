package pl.wsb.kasyno.wallet.repository;

import pl.wsb.kasyno.wallet.entity.TransactionType;

import java.math.BigDecimal;

/**
 * Projekcja (LAB 04, P3): jeden wiersz zestawienia obrotu portfeli. Spring Data sam tworzy implementację,
 * a wartości getterów bierze z aliasów zapytania {@link WalletTransactionRepository#findTurnover}.
 */
public interface TransactionTurnover {

    TransactionType getTransactionType();

    long getTransactionCount();

    /** Suma kwot ze znakiem: dla zakładów ({@link TransactionType#BET}) ujemna. */
    BigDecimal getTotalAmount();
}
