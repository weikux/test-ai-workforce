package com.tw.auction.controller.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class AuctionCommissionResponse {
    private String id;

    private String userId;

    private String sellerName;

    private String sellerTel;

    private BigDecimal startingPrice;

}
