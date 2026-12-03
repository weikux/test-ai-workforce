package com.tw.auction.usecase.service;

import com.tw.auction.configration.exception.AuctionExpiredException;
import com.tw.auction.controller.dto.*;
import com.tw.auction.infrastructure.constant.BidingRequisitionStatus;
import com.tw.auction.infrastructure.constant.AuctionStatus;
import com.tw.auction.infrastructure.entity.AuctionInvitation;
import com.tw.auction.infrastructure.entity.BidingRequisition;
import com.tw.auction.infrastructure.repository.AuctionInvitationRepository;
import com.tw.auction.infrastructure.repository.BidingRequisitionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

public class BidingRequisitionServiceTest extends ServiceTestBase {

    @Autowired
    private BidingRequisitionService bidingRequisitionService;

    @MockBean
    private BidingRequisitionRepository bidingRequisitionRepository;

    @MockBean
    private AuctionInvitationRepository auctionInvitationRepository;

    @Captor
    private ArgumentCaptor<BidingRequisition> mockBidingRequisition;

    @BeforeEach
    void setup() {
        when(auctionInvitationRepository.findById("invitationId")).thenReturn(
                Optional.of(AuctionInvitation.builder().id("invitationId").auctionStatus(AuctionStatus.CREATED).build()));
    }

    @Test
    void should_save_Biding_Requisition_successful() {
        when(bidingRequisitionRepository.save(mockBidingRequisition.capture())).thenReturn(BidingRequisition.builder()
                .bidderTel("119").earnestMoney(BigDecimal.valueOf(12000))
                .userId("userId")
                .invitationId("invitationId").build());

        CreateBidingRequisitionResponse savedBidingRequisition = bidingRequisitionService.create(
                "userId", "invitationId",  CreateBidingRequisitionRequest.builder().build());

        assertThat(mockBidingRequisition.getValue().getInvitationId()).isEqualTo("invitationId");
        assertThat(mockBidingRequisition.getValue().getUserId()).isEqualTo("userId");
        assertThat(savedBidingRequisition.getBidderTel()).isEqualTo("119");
        assertThat(savedBidingRequisition.getInvitationId()).isEqualTo("invitationId");
        assertThat(savedBidingRequisition.getEarnestMoney()).isEqualByComparingTo(BigDecimal.valueOf(12000));
        assertThat(savedBidingRequisition.getStatus()).isEqualTo(BidingRequisitionStatus.CREATED);
    }

    @Test
    void should_throw_auction_expired_exception_when_auction_invitation_status_is_SOLD() {
        when(auctionInvitationRepository.findById("soldInvitationId")).thenReturn(
                Optional.of(AuctionInvitation.builder().id("soldInvitationId").auctionStatus(AuctionStatus.SOLD).build()));

        assertThrows(AuctionExpiredException.class, () -> bidingRequisitionService.create(
                    "userId", "soldInvitationId",  CreateBidingRequisitionRequest.builder().build()));
    }

    @Test
    void should_get_biding_requisition_by_id() {
        when(bidingRequisitionRepository.findById(100L)).thenReturn(
                Optional.of(BidingRequisition.builder().invitationId("invitationId").userId("user001").bidderTel("123").earnestMoney(BigDecimal.valueOf(12000)).build()));
        GetBidingRequisitionResponse getBidingRequisitionResponse = bidingRequisitionService.findById(100L);
        assertThat(getBidingRequisitionResponse.getUserId()).isEqualTo("user001");
        assertThat(getBidingRequisitionResponse.getInvitationId()).isEqualTo("invitationId");
        assertThat(getBidingRequisitionResponse.getEarnestMoney()).isEqualByComparingTo(BigDecimal.valueOf(12000));
        assertThat(getBidingRequisitionResponse.getBidderTel()).isEqualTo("123");
    }
}
