package com.violearamburuu.splitty.DTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecordSettlementRequest (@NotNull Long toUserId, @Positive @NotNull BigDecimal amount, @NotNull LocalDate date){
}
