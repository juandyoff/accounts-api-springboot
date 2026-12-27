package io.github.juandyoff.accounts.account;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AccountRepository extends JpaRepository<Account, Long> {

  Optional<Account> findByNumber(String number);

  @Query(value = "select next value for account_number_seq", nativeQuery = true)
  long nextSequence();
}
