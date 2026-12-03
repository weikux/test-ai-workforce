package com.tw.auction;

import com.tw.auction.controller.dto.AuctionCommissionRequest;
import com.tw.auction.infrastructure.entity.AuctionCommission;
import com.tw.auction.infrastructure.repository.AuctionCommissionRepository;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AuctionCommissionEndpointTest extends ApiTestBase {
    @Autowired
    private AuctionCommissionRepository auctionCommissionRepository;

    @Test
    public void shouldCreateAuctionCommission_successful() {
        AuctionCommissionRequest auctionCommissionRequest = AuctionCommissionRequest.builder().userId("001").sellerName("Tom").build();

        RequestSpecification request = given()
                .header("Content-Type", "application/json")
                .body(auctionCommissionRequest);
        // when:
        Response response = given().spec(request)
                .post("/auction-commissions");
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK.value());
        Optional<AuctionCommission> auctionCommission = auctionCommissionRepository.findByUserId("001");
        assertTrue(auctionCommission.isPresent());
        assertEquals("Tom", auctionCommission.get().getSellerName());
    }

}
