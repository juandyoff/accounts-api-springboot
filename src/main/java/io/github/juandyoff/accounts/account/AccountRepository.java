package io.github.juandyoff.accounts.account;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AccountRepository extends JpaRepository<Account, Long> {

  Optional<Account> findByNumber(String number);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from Account a where a.number = :number")
  Optional<Account> findByNumberForUpdate(String number);

  @Query(value = "select next value for account_number_seq", nativeQuery = true)
  long nextSequence();
}
