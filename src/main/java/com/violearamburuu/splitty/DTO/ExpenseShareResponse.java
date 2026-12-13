package com.violearamburuu.splitty.DTO;

import java.math.BigDecimal;

public record ExpenseShareResponse(long userId, String name, BigDecimal owedAmount) {
}
