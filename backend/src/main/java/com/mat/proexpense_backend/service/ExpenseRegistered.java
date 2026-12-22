package com.mat.proexpense_backend.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import com.mat.proexpense_backend.enums.PaymentMethod;

/** Published once for each registration, however many installments it creates. Holds plain values only. */
public record ExpenseRegistered(
    UUID accountId,
    UUID registrantId,
    String expenseName,
    String description,
    BigDecimal totalAmount,
    PaymentMethod paymentMethod,
    LocalDate expenseDate,
    int installmentsNumber) {
}
