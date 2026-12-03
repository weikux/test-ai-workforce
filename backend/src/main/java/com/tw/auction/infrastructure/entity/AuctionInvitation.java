package com.tw.auction.infrastructure.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tw.auction.infrastructure.constant.AuctionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.GenericGenerator;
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
@Table(name = "auction_invitation")
public class AuctionInvitation {

    @Id
    @GeneratedValue(generator = "auction_invitation_id_generator")
    @GenericGenerator(name = "auction_invitation_id_generator",
            strategy = "com.tw.auction.infrastructure.generator.AuctionInvitationIdGenerator")
    private String id;

    private String userId;

    private String sellerName;

    private String auctionItemId;

    private Date startBidingTime;

    private String sellerTel;

    @Enumerated(EnumType.STRING)
    private AuctionStatus auctionStatus;

    private BigDecimal startingPrice;

    private String createUser;

    private String updateUser;

    @UpdateTimestamp
    private Date updatedTime;

    @CreationTimestamp
    private Date createdTime;
}
