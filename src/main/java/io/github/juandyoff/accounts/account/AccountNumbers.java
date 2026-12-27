package io.github.juandyoff.accounts.account;

/**
 * Fourteen-digit account numbers: branch (3), sequence (8), currency (1) and two ISO 7064 MOD 97-10
 * check digits, the scheme IBANs use.
 */
final class AccountNumbers {

  private static final String BRANCH = "191";

  private AccountNumbers() {}

  static String generate(long sequence, Currency currency) {
    if (sequence < 0 || sequence > 99_999_999L) {
      throw new IllegalArgumentException("Sequence does not fit in 8 digits: " + sequence);
    }
    String base = BRANCH + "%08d".formatted(sequence) + currency.digit();
    long check = 98 - Long.parseLong(base + "00") % 97;
    return base + "%02d".formatted(check);
  }

  static boolean isValid(String number) {
    return number.matches("[0-9]{14}") && Long.parseLong(number) % 97 == 1;
  }
}
