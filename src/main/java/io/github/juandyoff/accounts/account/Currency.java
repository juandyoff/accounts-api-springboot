package io.github.juandyoff.accounts.account;

public enum Currency {
  PEN('0'),
  USD('1');

  private final char digit;

  Currency(char digit) {
    this.digit = digit;
  }

  char digit() {
    return digit;
  }
}
