package com.tw.auction.usecase.service;

import com.tw.auction.controller.dto.CreateAuctionInvitationRequest;
import com.tw.auction.controller.dto.CreateAuctionInvitationResponse;
import com.tw.auction.infrastructure.entity.AuctionInvitation;
import com.tw.auction.infrastructure.repository.AuctionInvitationRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.math.BigDecimal;
import java.sql.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

public class AuctionInvitationServiceTest extends ServiceTestBase {

    @Autowired
    private AuctionInvitationService auctionInvitationService;

    @MockBean
    private AuctionInvitationRepository auctionInvitationRepository;

    @Captor
    private ArgumentCaptor<AuctionInvitation> mockAuctionInvitation;

    @Test
    void should_save_auction_invitation_successful() {
        when(auctionInvitationRepository.save(mockAuctionInvitation.capture())).thenReturn(AuctionInvitation.builder()
                .sellerName("张三").startingPrice(BigDecimal.valueOf(12000))
                .auctionItemId("auctionItemId").startBidingTime(Date.valueOf("2020-02-05")).build());
        CreateAuctionInvitationResponse savedAuctionInvitation = auctionInvitationService.create(CreateAuctionInvitationRequest.builder().build());
        assertThat(savedAuctionInvitation.getSellerName()).isEqualTo("张三");
        assertThat(savedAuctionInvitation.getAuctionItemId()).isEqualTo("auctionItemId");
        assertThat(savedAuctionInvitation.getStartingPrice()).isEqualByComparingTo(BigDecimal.valueOf(12000));
        assertThat(savedAuctionInvitation.getStartBidingTime()).isEqualTo(Date.valueOf("2020-02-05"));
    }
}
