package com.violearamburuu.splitty.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SettlementResponse (long id, long fromUserId, String fromUserName, long toUserId, String toUserName, long groupId, BigDecimal amount, LocalDate date){
}
