package com.tw.auction.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tw.auction.controller.dto.AuctionCommissionRequest;
import com.tw.auction.controller.dto.AuctionCommissionResponse;
import com.tw.auction.usecase.service.AuctionCommissionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuctionCommissionController.class)
public class AuctionCommissionControllerTest extends ControllerTestBase {

    private static final String ROOT_PATH = "/auction-commissions";

    @MockBean
    private AuctionCommissionService auctionCommissionService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void should_create_auction_commission_successful() throws Exception {
        when(auctionCommissionService.create(any())).thenReturn(AuctionCommissionResponse.builder().sellerName("张三").build());
        mvc.perform(post(ROOT_PATH)
                .content(objectMapper.writeValueAsString(AuctionCommissionRequest.builder().sellerName("张三").build()))
                .accept(APPLICATION_JSON).contentType(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sellerName", is("张三")));
    }

}
