package com.tw.auction.usecase.service;

import com.tw.auction.controller.dto.AuctionCommissionRequest;
import com.tw.auction.controller.dto.AuctionCommissionResponse;
import com.tw.auction.infrastructure.repository.AuctionCommissionRepository;
import com.tw.auction.infrastructure.entity.AuctionCommission;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

public class AuctionCommissionServiceTest extends ServiceTestBase {

    @Autowired
    private AuctionCommissionService auctionCommissionService;

    @MockBean
    private AuctionCommissionRepository auctionCommissionRepository;

    @Captor
    private ArgumentCaptor<AuctionCommission> mockAuctionCommission;

    @Test
    void should_save_auction_commission_successful() {
        when(auctionCommissionRepository.save(mockAuctionCommission.capture())).thenReturn(AuctionCommission.builder()
                .sellerName("张三").startingPrice(BigDecimal.valueOf(12000)).build());
        AuctionCommissionResponse savedAuctionCommission = auctionCommissionService.create(AuctionCommissionRequest.builder().build());
        assertThat(savedAuctionCommission.getSellerName()).isEqualTo("张三");
        assertThat(savedAuctionCommission.getStartingPrice()).isEqualByComparingTo(BigDecimal.valueOf(12000));
    }
}
