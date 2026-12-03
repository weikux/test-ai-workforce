package com.tw.auction.infrastructure.mq.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Bid implements Serializable {

    private Integer bidMultiplier;

    private String invitationId;

    private String userId;

    private Date triggerTime;
}
