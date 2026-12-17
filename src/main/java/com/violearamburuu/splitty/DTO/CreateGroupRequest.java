package com.violearamburuu.splitty.DTO;

import jakarta.validation.constraints.NotBlank;

public record CreateGroupRequest(@NotBlank String name, String description) {}