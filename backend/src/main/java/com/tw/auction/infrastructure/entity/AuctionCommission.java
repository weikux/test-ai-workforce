package com.tw.auction.infrastructure.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.Id;
import javax.persistence.Table;
import java.math.BigDecimal;
import java.util.Date;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Table(name = "auction_commission")
public class AuctionCommission {

    @Id
    @GeneratedValue(generator = "auction_commission_id_generator")
    @GenericGenerator(name = "auction_commission_id_generator",
            strategy = "com.tw.auction.infrastructure.generator.AuctionCommissionIdGenerator")
    private String id;

    private String userId;

    private String sellerName;

    private String sellerTel;

    private BigDecimal startingPrice;

    private String createUser;

    private String updateUser;

    @UpdateTimestamp
    private Date updatedTime;

    @CreationTimestamp
    private Date createdTime;
}
