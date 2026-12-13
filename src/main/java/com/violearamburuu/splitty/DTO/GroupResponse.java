package com.violearamburuu.splitty.DTO;

import com.violearamburuu.splitty.model.GroupRole;

public record GroupResponse (long id, String name, String description, GroupRole role) {
}
