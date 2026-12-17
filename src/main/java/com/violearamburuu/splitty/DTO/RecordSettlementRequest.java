package com.violearamburuu.splitty.DTO;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecordSettlementRequest (@NotNull Long toUserId, @Positive @NotNull @Digits(integer = 10, fraction = 2) BigDecimal amount, @NotNull LocalDate date){
}
