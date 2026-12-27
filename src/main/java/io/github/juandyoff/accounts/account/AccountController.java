package io.github.juandyoff.accounts.account;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

  private final AccountService service;

  public AccountController(AccountService service) {
    this.service = service;
  }

  @PostMapping
  @ApiResponse(responseCode = "201", description = "Created", useReturnTypeSchema = true)
  public ResponseEntity<AccountResponse> openAccount(
      @Valid @RequestBody OpenAccountRequest request) {
    AccountResponse account = AccountResponse.from(service.open(request));
    return ResponseEntity.created(URI.create("/api/v1/accounts/" + account.number())).body(account);
  }

  @GetMapping("/{number}")
  public AccountResponse getAccount(@PathVariable @ValidAccountNumber String number) {
    return AccountResponse.from(service.get(number));
  }

  @GetMapping("/{number}/movements")
  public MovementsResponse listMovements(
      @PathVariable @ValidAccountNumber String number,
      @RequestParam(defaultValue = "0") @PositiveOrZero int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return MovementsResponse.from(service.movements(number, page, size));
  }
}
