# accounts-api-springboot

[![CI](https://github.com/juandyoff/accounts-api-springboot/actions/workflows/ci.yml/badge.svg)](https://github.com/juandyoff/accounts-api-springboot/actions/workflows/ci.yml)

A REST API for bank accounts in soles and dollars. It opens accounts, moves money between
them and keeps a statement of every movement. A transfer either changes both balances and
writes both statement lines or changes nothing, also when many arrive at once for the same
account.

Java 17, Spring Boot 4.2, Spring Data JPA, H2.

## Run it

Requires JDK 17, or only Docker. The API does not start without a password.

```bash
API_PASSWORD=choose-one ./mvnw spring-boot:run

# or
cp .env.example .env               # and edit the password
docker build -t accounts-api .
docker run --env-file .env -p 8080:8080 accounts-api
```

Swagger UI is at `http://localhost:8080/swagger-ui.html`; the contract is committed in
[docs/openapi.yaml](docs/openapi.yaml).

| Endpoint | |
|---|---|
| `POST /api/v1/accounts` | open an account with an opening deposit |
| `GET /api/v1/accounts/{number}` | holder, currency and balance |
| `GET /api/v1/accounts/{number}/movements` | statement, newest first, paged |
| `POST /api/v1/transfers` | move money between two accounts of the same currency |
| `GET /api/v1/transfers/{id}` | one transfer |
| `GET /actuator/health` | public health check |

| Variable | Meaning | Default |
|---|---|---|
| `API_PASSWORD` | HTTP Basic password | required |
| `API_USERNAME` | HTTP Basic user | `api` |
| `TRANSFER_MAX_AMOUNT` | limit per transfer | `50000.00` |
| `LOCK_TIMEOUT_MS` | how long a transfer waits for a busy account | `3000` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | JDBC connection | in-memory H2 |
| `PORT` | HTTP port | `8080` |

## Tests

```bash
./mvnw verify                 # unit and MockMvc integration tests
./mvnw spotless:check         # google-java-format
```

`TransferIntegrityTest` is the one to read first. It makes the last write of a transfer fail
and checks that nothing changed, sends 20 withdrawals at once to an account that can pay
five, and runs 100 transfers in opposite directions between two accounts. Removing the lock
or the lock order makes it fail.

After an intended API change, regenerate the contract with
`./mvnw test -Dtest=OpenApiContractTest -Dopenapi.update=true`.

## Design decisions

- **Pessimistic locks, taken in account number order.** Two transfers from the same account
  must see each other's balance, so each one locks both rows before reading them. Optimistic
  locking would also be correct, but a busy account would keep failing and retrying. The fixed
  order is what prevents a deadlock when A pays B while B pays A.
- **The balance is stored, and every change also writes a ledger line with the resulting
  balance.** Reading a balance stays a single-row lookup, and the statement can always be
  added up to check it. The tests do exactly that.
- **`CHECK (balance >= 0)` in the database as well as in the code.** The code gives the useful
  message; the constraint protects the money if someone adds a path that skips the code.
- **Check digits in account numbers.** They use MOD 97-10, as IBANs do, so one wrong digit or
  two swapped neighbours is a 400 before any query runs, not a transfer to a stranger.
- **Errors are RFC 9457 problem documents with a `code`.** Clients branch on
  `INSUFFICIENT_FUNDS`, not on a sentence. Malformed input is 400, a broken banking rule is
  422, and a busy account is 503, which is safe to retry because nothing was written.

Limits: there is no idempotency key, so a client that loses the response must check the
statement before sending the transfer again. The single credential identifies a calling
system, not a customer. H2 in memory loses its data on restart; `schema.sql` is plain SQL but
has only been run on H2.

## Example

```
$ curl -u api:$API_PASSWORD -H 'Content-Type: application/json' localhost:8080/api/v1/transfers \
    -d '{"sourceAccount":"19110000001034","targetAccount":"19110000002004","amount":250.75,"currency":"PEN","description":"December rent"}'
{"id":"e2862c61-8cf2-46a4-8a80-e7a188afcc44","sourceAccount":"19110000001034","targetAccount":"19110000002004","amount":250.75,"currency":"PEN","description":"December rent","createdAt":"2026-12-27T15:53:33.415372Z"}

$ curl -u api:$API_PASSWORD -H 'Content-Type: application/json' localhost:8080/api/v1/transfers \
    -d '{"sourceAccount":"19110000001034","targetAccount":"19110000002004","amount":900,"currency":"PEN"}'
{"detail":"Account 19110000001034 does not have enough funds","status":422,"title":"Unprocessable Content","code":"INSUFFICIENT_FUNDS"}

$ curl -u api:$API_PASSWORD localhost:8080/api/v1/accounts/19110000001034/movements
{"items":[{"type":"TRANSFER_OUT","amount":250.75,"balanceAfter":749.25,"transferId":"e2862c61-8cf2-46a4-8a80-e7a188afcc44","createdAt":"2026-12-27T15:53:33.418680Z"},{"type":"OPENING","amount":1000.00,"balanceAfter":1000.00,"transferId":null,"createdAt":"2026-12-27T15:53:32.707658Z"}],"page":0,"size":20,"totalItems":2}
```

## License

MIT
