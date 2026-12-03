package com.tw.auction.infrastructure.repository;

import com.tw.auction.infrastructure.entity.AuctionCommission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuctionCommissionRepository extends JpaRepository<AuctionCommission, String> {
    Optional<AuctionCommission> findByUserId(String userId);
}
