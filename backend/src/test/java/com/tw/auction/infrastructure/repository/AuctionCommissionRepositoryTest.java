package com.tw.auction.infrastructure.repository;

import com.tw.auction.infrastructure.entity.AuctionCommission;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;


import static org.assertj.core.api.Assertions.assertThat;

public class AuctionCommissionRepositoryTest extends RepositoryTestBase {

    @Autowired
    private AuctionCommissionRepository auctionCommissionRepository;

    @Test
    void should_create_auction_commission_when_not_exist() {
        final AuctionCommission savedAuctionCommission = auctionCommissionRepository.save(AuctionCommission.builder().build());
        assertThat(savedAuctionCommission.getId()).isNotBlank();
    }
}
