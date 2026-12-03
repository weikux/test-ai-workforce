package com.tw.auction.infrastructure.repository;

import com.tw.auction.infrastructure.entity.BidingRequisition;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

public class BidingRequisitionRepositoryTest extends RepositoryTestBase {

    @Autowired
    private BidingRequisitionRepository BidingRequisitionRepository;

    @Test
    void should_create_biding_requisition_successful() {
        final BidingRequisition savedBidingRequisition = BidingRequisitionRepository.save(BidingRequisition.builder().build());
        assertThat(savedBidingRequisition.getId()).isNotNull();
    }
    @Test
    void should_get_biding_requisition_by_id() {
        final BidingRequisition savedBidingRequisition = BidingRequisitionRepository.save(
                BidingRequisition.builder().userId("userId").build());

        Optional<BidingRequisition> bidingRequisitionRepositoryById = BidingRequisitionRepository.findById(savedBidingRequisition.getId());
        assertThat(bidingRequisitionRepositoryById.isPresent()).isTrue();
        assertThat(bidingRequisitionRepositoryById.get()).isEqualTo(savedBidingRequisition);
        assertThat(bidingRequisitionRepositoryById.get().getUserId()).isEqualTo("userId");
    }
}
