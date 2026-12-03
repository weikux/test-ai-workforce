package com.tw.auction.usecase.service;

import com.tw.auction.controller.dto.AuctionCommissionRequest;
import com.tw.auction.controller.dto.AuctionCommissionResponse;
import com.tw.auction.usecase.mapper.AuctionCommissionMapper;
import com.tw.auction.infrastructure.repository.AuctionCommissionRepository;
import com.tw.auction.infrastructure.entity.AuctionCommission;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;

@Service
@RequiredArgsConstructor(onConstructor_ = {@Autowired})
public class AuctionCommissionService {

    private final AuctionCommissionRepository auctionCommissionRepository;

    private final AuctionCommissionMapper auctionCommissionMapper;

    @Transactional
    public AuctionCommissionResponse create(AuctionCommissionRequest auctionCommissionRequest) {
        AuctionCommission savedAuctionCommission = auctionCommissionRepository
                .save(auctionCommissionMapper.toAuctionCommission(auctionCommissionRequest));
        return auctionCommissionMapper.toAuctionCommissionResponse(savedAuctionCommission);
    }
}
