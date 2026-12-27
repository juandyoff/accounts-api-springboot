package io.github.juandyoff.accounts.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AccountNumbersTest {

  @Test
  void encodesBranchSequenceAndCurrency() {
    assertThat(AccountNumbers.generate(42, Currency.PEN)).startsWith("191000000420").hasSize(14);
    assertThat(AccountNumbers.generate(42, Currency.USD)).startsWith("191000000421").hasSize(14);
  }

  @Test
  void everyGeneratedNumberIsValid() {
    for (long sequence = 0; sequence < 500; sequence++) {
      assertThat(AccountNumbers.isValid(AccountNumbers.generate(sequence, Currency.PEN))).isTrue();
    }
  }

  @Test
  void detectsAnySingleWrongDigit() {
    String number = AccountNumbers.generate(10_000_001, Currency.PEN);
    for (int i = 0; i < number.length(); i++) {
      for (char digit = '0'; digit <= '9'; digit++) {
        if (digit != number.charAt(i)) {
          String mistyped = number.substring(0, i) + digit + number.substring(i + 1);
          assertThat(AccountNumbers.isValid(mistyped)).as(mistyped).isFalse();
        }
      }
    }
  }

  @Test
  void detectsSwappedAdjacentDigits() {
    String number = AccountNumbers.generate(12_345_678, Currency.PEN);
    for (int i = 0; i < number.length() - 1; i++) {
      if (number.charAt(i) != number.charAt(i + 1)) {
        String swapped =
            number.substring(0, i)
                + number.charAt(i + 1)
                + number.charAt(i)
                + number.substring(i + 2);
        assertThat(AccountNumbers.isValid(swapped)).as(swapped).isFalse();
      }
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "191", "1910000004200000", "19100000042abc", "１９１００００００４２０１１"})
  void rejectsAnythingThatIsNotFourteenDigits(String value) {
    assertThat(AccountNumbers.isValid(value)).isFalse();
  }

  @ParameterizedTest
  @ValueSource(longs = {-1, 100_000_000})
  void refusesSequencesThatDoNotFit(long sequence) {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> AccountNumbers.generate(sequence, Currency.PEN));
  }
}
