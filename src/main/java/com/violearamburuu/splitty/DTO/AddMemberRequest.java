package com.violearamburuu.splitty.DTO;

import jakarta.validation.constraints.*;

public record AddMemberRequest (@NotBlank @Email String email) {
}
