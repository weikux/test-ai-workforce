package com.tw.auction.infrastructure.repository;

import com.tw.auction.infrastructure.entity.AuctionInvitation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

public class AuctionInvitationRepositoryTest extends RepositoryTestBase {

    @Autowired
    private AuctionInvitationRepository auctionInvitationRepository;

    @Test
    void should_create_auction_invitation_successful() {
        final AuctionInvitation savedAuctionInvitation = auctionInvitationRepository.save(AuctionInvitation.builder().build());
        assertThat(savedAuctionInvitation.getId()).isNotBlank();
    }
}
