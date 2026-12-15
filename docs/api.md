# API reference

[← Back to the readme](../readme.md)

The API has no web frontend; interact with it using an API client (Postman, IntelliJ HTTP Client, `curl`, etc.). To try the full flow by hand, see [Trying the API](development.md#trying-the-api).

All endpoints except register and login require an `Authorization: Bearer <token>` header.

## Auth and users

| Endpoint | Description |
|----------|-------------|
| `POST /auth/register` | Create a user and receive a JWT |
| `POST /auth/login` | Log in and receive a JWT |
| `GET /users/me` | Get your profile |
| `GET /users/me/settlements` | List the settlements you paid or received |

## Groups

| Endpoint | Who | Description |
|----------|-----|-------------|
| `GET /groups` | Any user | List your groups |
| `POST /groups` | Any user | Create a group (you become its owner) |
| `GET /groups/{groupId}` | Member | Get a group |
| `PATCH /groups/{groupId}` | Owner | Update the name or description |
| `DELETE /groups/{groupId}` | Owner | Delete a group and its history, if all balances are settled |
| `GET /groups/{groupId}/members` | Member | List the members |
| `POST /groups/{groupId}/members` | Owner | Add a user by email |
| `DELETE /groups/{groupId}/members/{userId}` | Owner, or the member leaving | Remove a member, if their balance is settled |
| `PUT /groups/{groupId}/owner` | Owner | Transfer ownership to another member |

An owner can't leave a group without transferring ownership first.

## Expenses, balances and settlements

| Endpoint | Who | Description |
|----------|-----|-------------|
| `GET /groups/{groupId}/expenses` | Member | List the expenses |
| `GET /groups/{groupId}/expenses/{expenseId}` | Member | Get an expense and its shares |
| `POST /groups/{groupId}/expenses` | Member | Record an expense you paid and how it's split |
| `DELETE /groups/{groupId}/expenses/{expenseId}` | Payer or owner | Delete an expense |
| `GET /groups/{groupId}/balances` | Member | Get each member's net balance |
| `GET /groups/{groupId}/suggested-transfers` | Member | Get the suggested payments to settle up |
| `GET /groups/{groupId}/settlements` | Member | List the recorded payments |
| `POST /groups/{groupId}/settlements` | Member | Record a payment you made to another member |
| `DELETE /groups/{groupId}/settlements/{settlementId}` | Payer or owner | Delete a recorded payment |

## Errors

Errors return a matching HTTP status and a JSON body:

```json
{
  "message": "This expense does not exist.",
  "status": 404,
  "timestamp": "2026-12-15T22:39:51.813Z"
}
```

| Status | When |
|--------|------|
| 400 | The request is invalid, such as shares that don't add up to the total |
| 401 | The credentials are wrong, or the token is missing or invalid |
| 403 | You aren't allowed to perform the action |
| 404 | The resource doesn't exist |
| 409 | The current state blocks the action, such as an unsettled balance or an email already in use |
| 500 | Something unexpected failed on the server |

Errors raised by Spring itself, such as malformed JSON or an unsupported method, use a different body, with `title` and `detail` instead of `message`.

## Example flow

1. `POST /auth/register` — create a user, receive a JWT.
2. `POST /groups` — create a group (you become its owner).
3. `POST /groups/{groupId}/members` — add another user by email.
4. `POST /groups/{groupId}/expenses` — record an expense and its split.
5. `GET /groups/{groupId}/balances` — see each member's net balance.
6. `GET /groups/{groupId}/suggested-transfers` — get the suggested payments to settle up.
7. `POST /groups/{groupId}/settlements` — record a payment; the balances update accordingly.
