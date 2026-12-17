package com.violearamburuu.splitty.DTO;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String email,@NotBlank String password) {}
