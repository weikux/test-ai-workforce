package com.tw.auction.controller.dto;

import com.tw.auction.infrastructure.constant.BidingRequisitionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class GetBidingRequisitionResponse {

    private Long id;

    private String userId;

    private BidingRequisitionStatus status;

    private BigDecimal earnestMoney;

    private String invitationId;

    private String bidderTel;

    private String createUser;

    private String updateUser;

    private Date updatedTime;

    private Date createdTime;
}
