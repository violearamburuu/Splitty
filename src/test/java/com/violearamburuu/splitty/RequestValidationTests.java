package com.violearamburuu.splitty;

import com.violearamburuu.splitty.DTO.CreateExpenseRequest;
import com.violearamburuu.splitty.DTO.RecordSettlementRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestValidationTests {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void createExpense_shareWithThreeDecimals_isInvalid() {
        CreateExpenseRequest request = new CreateExpenseRequest(
                new BigDecimal("100"), LocalDate.now(), "Dinner",
                Map.of(1L, new BigDecimal("33.333"), 2L, new BigDecimal("66.667")));

        Set<ConstraintViolation<CreateExpenseRequest>> violations = validator.validate(request);

        assertFalse(violations.isEmpty());
    }

    @Test
    void createExpense_amountWithThreeDecimals_isInvalid() {
        CreateExpenseRequest request = new CreateExpenseRequest(
                new BigDecimal("100.005"), LocalDate.now(), "Dinner",
                Map.of(1L, new BigDecimal("50.00"), 2L, new BigDecimal("50.00")));

        Set<ConstraintViolation<CreateExpenseRequest>> violations = validator.validate(request);

        assertFalse(violations.isEmpty());
    }

    @Test
    void createExpense_twoDecimals_isValid() {
        CreateExpenseRequest request = new CreateExpenseRequest(
                new BigDecimal("100.00"), LocalDate.now(), "Dinner",
                Map.of(1L, new BigDecimal("33.33"), 2L, new BigDecimal("66.67")));

        Set<ConstraintViolation<CreateExpenseRequest>> violations = validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    @Test
    void recordSettlement_amountWithThreeDecimals_isInvalid() {
        RecordSettlementRequest request = new RecordSettlementRequest(
                2L, new BigDecimal("30.005"), LocalDate.now());

        Set<ConstraintViolation<RecordSettlementRequest>> violations = validator.validate(request);

        assertFalse(violations.isEmpty());
    }

    @Test
    void recordSettlement_twoDecimals_isValid() {
        RecordSettlementRequest request = new RecordSettlementRequest(
                2L, new BigDecimal("30.50"), LocalDate.now());

        Set<ConstraintViolation<RecordSettlementRequest>> violations = validator.validate(request);

        assertTrue(violations.isEmpty());
    }
}
