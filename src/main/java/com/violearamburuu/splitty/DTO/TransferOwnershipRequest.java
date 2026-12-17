package com.violearamburuu.splitty.DTO;

import jakarta.validation.constraints.NotNull;

public record TransferOwnershipRequest(@NotNull Long userId) {
}
