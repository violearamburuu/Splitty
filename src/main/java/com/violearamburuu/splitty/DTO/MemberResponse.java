package com.violearamburuu.splitty.DTO;

import com.violearamburuu.splitty.model.GroupRole;

public record MemberResponse(String name, long userId, GroupRole role) {
}
