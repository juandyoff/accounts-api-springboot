package io.github.juandyoff.accounts.transfer;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TransferRepository extends JpaRepository<Transfer, UUID> {

  @Query("select t from Transfer t join fetch t.source join fetch t.target where t.id = :id")
  Optional<Transfer> findWithAccounts(UUID id);
}
