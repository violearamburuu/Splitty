package com.violearamburuu.splitty.DTO;

import com.violearamburuu.splitty.model.ExpenseShare;
import com.violearamburuu.splitty.model.User;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record CreateExpenseRequest(
        @Positive @NotNull @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotNull LocalDate date, String description,
        @NotEmpty  Map<Long, @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal> shares
) {}
