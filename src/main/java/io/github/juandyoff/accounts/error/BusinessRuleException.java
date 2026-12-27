package io.github.juandyoff.accounts.error;

/** A well-formed request that a banking rule does not allow. */
public class BusinessRuleException extends RuntimeException {

  private final String code;

  public BusinessRuleException(String code, String message) {
    super(message);
    this.code = code;
  }

  public String getCode() {
    return code;
  }
}
