package com.tw.auction.infrastructure.repository;

import com.tw.auction.infrastructure.entity.AuctionInvitation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuctionInvitationRepository extends JpaRepository<AuctionInvitation, String> {
}
