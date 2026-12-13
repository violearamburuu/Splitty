package com.violearamburuu.splitty.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ExpenseDetailResponse(long id, BigDecimal amount, long paidById, long groupId, String description, LocalDate date, List<ExpenseShareResponse> sharesDetails) {
}
