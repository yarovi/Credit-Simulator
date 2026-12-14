package org.yasmani.io.creditsimulator.credit.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CreditOfferSelectionJpaRepository extends JpaRepository<CreditOfferSelectionEntity, UUID> {

  boolean existsByCustomerId(UUID customerId);

  @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from CreditOfferSelectionEntity s where s.customerId = :customerId")
  Optional<CreditOfferSelectionEntity> findByCustomerIdForUpdate(@Param("customerId") UUID customerId);
}
