# Architecture decisions

[← Back to the readme](../readme.md)

- **`BigDecimal` for all monetary values.** Money is never represented with `double` or `int`. Floating-point types can't represent decimal values exactly (`0.1 + 0.2 != 0.3`), and for an app whose entire job is splitting amounts that must sum precisely to a total, those rounding errors would break balance reconciliation. `BigDecimal` represents decimals exactly. Comparisons use `compareTo` (never `==`) to avoid scale pitfalls (`30` vs `30.00`).

- **`GroupMembership` as a join entity.** The User↔Group relationship isn't a plain many-to-many — each membership carries a **role**. Modeling it as its own entity (rather than a bare collection on `Group`) allows storing that extra data per membership, which is what makes the owner-only permission rules possible.

- **Enum for roles, not a boolean or string.** A member's role (`OWNER` / `MEMBER`) is a fixed, known set of values, so it's an `enum` — giving compile-time type safety (an invalid role can't be constructed) over a `String`, and room to extend beyond two values that a `boolean` wouldn't allow. Persisted with `@Enumerated(EnumType.STRING)` so reordering enum constants can't silently corrupt stored data.

- **DTOs to separate the API from the entities.** Controllers never expose JPA entities directly. Request/response DTOs define exactly what crosses the HTTP boundary — this keeps sensitive fields (e.g. password hashes) out of responses, prevents clients from setting fields they shouldn't, and decouples the public API from the database schema.

- **Authorization per group, not per user.** Roles live on the membership, so the same user can own one group and be a regular member of another. A global Spring Security role can't express that, so controllers use `@PreAuthorize` with a small `GroupSecurity` bean that checks the caller's membership in the group from the URL. The caller's identity always comes from the JWT, never from the request body.

- **Per-group balance design.** Balances are calculated within the context of a group (`GET /groups/{id}/balances`), and the settle-up suggestion (`GET /groups/{id}/suggested-transfers`) is scoped the same way. This keeps the debt model intuitive: you settle up *within* the group whose expenses created the debt.

- **Debt simplification as a computed result, not stored data.** The suggested "who pays whom" transfers are derived from the current balances on each request, never persisted — they'd go stale the moment an expense changed. See [Debt simplification](debt-simplification.md) for the algorithm. Only real events (`Settlement`s) are stored. This same "don't store what you can derive" principle keeps the schema clean.
