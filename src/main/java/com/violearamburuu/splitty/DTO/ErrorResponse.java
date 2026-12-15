package com.violearamburuu.splitty.DTO;

import java.time.Instant;

public record ErrorResponse(String message, int status, Instant timestamp) {
}
