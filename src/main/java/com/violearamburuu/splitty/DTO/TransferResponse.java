package com.violearamburuu.splitty.DTO;

import java.math.BigDecimal;

public record TransferResponse (long fromUserId, String fromUserName, long toUserId, String toUserName, BigDecimal amount) {
}
