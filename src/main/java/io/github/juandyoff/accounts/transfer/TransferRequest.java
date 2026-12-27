package io.github.juandyoff.accounts.transfer;

import io.github.juandyoff.accounts.account.Currency;
import io.github.juandyoff.accounts.account.ValidAccountNumber;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record TransferRequest(
    @NotNull @ValidAccountNumber String sourceAccount,
    @NotNull @ValidAccountNumber String targetAccount,
    @NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal amount,
    @NotNull Currency currency,
    @Size(max = 140) String description) {}
