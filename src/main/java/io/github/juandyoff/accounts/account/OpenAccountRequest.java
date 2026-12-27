package io.github.juandyoff.accounts.account;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record OpenAccountRequest(
    @NotBlank @Size(max = 80) String holderName,
    @NotNull Currency currency,
    @NotNull @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal openingDeposit) {}
