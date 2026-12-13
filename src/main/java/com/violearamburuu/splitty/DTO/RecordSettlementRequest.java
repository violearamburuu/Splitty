package com.violearamburuu.splitty.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecordSettlementRequest (long toUserId, BigDecimal amount, LocalDate date){
}
