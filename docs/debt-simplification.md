# Debt simplification

[← Back to the readme](../readme.md)

The core algorithmic feature of Splitty. Given all the expenses in a group, it answers: **how can everyone settle up with as few payments as possible?**

## The problem

When people share expenses, debts pile up in tangled ways. Consider a group where, after a weekend trip:

- Ana is owed **$40**
- Beto owes **$25**
- Caro owes **$15**

A naive approach would replay every individual debt as its own payment. But that creates unnecessary transfers — money bouncing between people when it could be netted out. The goal is to settle all balances with as **few transfers** as possible.

## Step 1 — Calculate net balances

Before simplifying, each person is reduced to a single number: their **net balance**.

For every expense:
- The **payer** is credited the full amount they paid.
- Each participant is debited their **share** of that expense.

For every recorded settlement:
- The person who **paid** is credited the amount.
- The person who **received** it is debited the amount.

A person's net balance is therefore `(expenses they paid + settlements they paid) − (their shares + settlements they received)`:
- **Positive** → they are owed money (a *creditor*).
- **Negative** → they owe money (a *debtor*).
- **Zero** → already settled.

In a consistent group, all balances sum to zero — every dollar owed by someone is owed *to* someone.

## Step 2 — Simplify the debts

With net balances in hand, the algorithm produces a short transfer list using a **greedy** strategy:

1. Split people into two pools: **debtors** (negative balance) and **creditors** (positive balance).
2. Take the person who owes the most and the person who is owed the most.
3. Transfer the **smaller** of the two amounts between them — the largest payment that can happen in one move.
4. That settles at least one of them (their balance hits zero and they leave the pool); the other remains with a reduced balance.
5. Repeat until every balance is zero.

Because each transfer zeroes out at least one person, the algorithm never makes a wasted payment. The last transfer zeroes out two, so `n` people with non-zero balances need at most `n − 1` transfers.

### Worked example

Starting balances: **Ana +40, Beto −25, Caro −15**.

```mermaid
graph LR
    Beto -- "$25" --> Ana
    Caro -- "$15" --> Ana
```

- Biggest debtor **Beto (−25)** pays biggest creditor **Ana (+40)** the smaller amount, **$25**. Beto → 0 (settled), Ana → +15.
- Biggest debtor **Caro (−15)** pays **Ana (+15)**, **$15**. Both → 0.
- **Done in 2 transfers.**

### Why greedy beats replaying debts

The real payoff shows up with **circular debt**. Suppose:

- Ana owes Beto $10
- Beto owes Caro $10
- Caro owes Ana $10

Replaying each debt literally would mean **three** payments. But netting the balances, everyone is at **zero** — the cycle cancels out completely. The algorithm produces **zero transfers**. This is exactly the redundancy the simplification removes.

## Complexity

The simplification is `O(n²)` in the number of people with non-zero balances — each transfer removes at least one person from the pool, and finding the largest debtor/creditor each round is a linear scan. For expense-sharing groups (a handful of members), this is trivially fast; the design prioritizes clarity and correctness over micro-optimization at a scale where it wouldn't matter.

> Note: the result is not guaranteed to be the minimum in every possible case. Finding the *provably* minimum number of transfers is a harder problem (related to subset-sum), which is out of scope here.

## Related decisions

Why transfers are never stored, why balances are scoped per group, and why amounts are compared with `compareTo` is covered in [Architecture decisions](architecture.md).
