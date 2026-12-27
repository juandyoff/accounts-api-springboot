package io.github.juandyoff.accounts.account;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
public class Account {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String number;
  private String holderName;

  @Enumerated(EnumType.STRING)
  private Currency currency;

  private BigDecimal balance;
  private Instant createdAt;

  protected Account() {}

  public Account(String number, String holderName, Currency currency, BigDecimal openingDeposit) {
    this.number = number;
    this.holderName = holderName;
    this.currency = currency;
    this.balance = openingDeposit.setScale(2);
    this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
  }

  public Long getId() {
    return id;
  }

  public String getNumber() {
    return number;
  }

  public String getHolderName() {
    return holderName;
  }

  public Currency getCurrency() {
    return currency;
  }

  public BigDecimal getBalance() {
    return balance;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
