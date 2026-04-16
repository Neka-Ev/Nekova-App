package com.nekova.backend.developer.repository;

import com.nekova.backend.developer.entity.RewardLedger;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RewardLedgerRepository extends JpaRepository<RewardLedger, Long> {
    boolean existsByIdempotencyKey(String idempotencyKey);
}

