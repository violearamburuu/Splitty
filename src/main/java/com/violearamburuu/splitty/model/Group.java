package com.violearamburuu.splitty.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "groups")
@NoArgsConstructor
public class Group {
    @Id
    @GeneratedValue
    private @Getter long id;
    private @Getter
    @Setter String name;
    private @Getter
    @Setter String description;

    public Group(String name, String description) {
        this.name = name;
        this.description = description;
    }
}