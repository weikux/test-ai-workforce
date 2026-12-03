package com.tw.auction.infrastructure.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tw.auction.infrastructure.constant.BidingRequisitionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.math.BigDecimal;
import java.util.Date;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Table(name = "biding_requisition")
public class BidingRequisition {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    private String userId;

    @Enumerated(EnumType.STRING)
    private BidingRequisitionStatus status;

    private BigDecimal earnestMoney;

    private String invitationId;

    private String bidderTel;

    private String createUser;

    private String updateUser;

    @UpdateTimestamp
    private Date updatedTime;

    @CreationTimestamp
    private Date createdTime;
}
