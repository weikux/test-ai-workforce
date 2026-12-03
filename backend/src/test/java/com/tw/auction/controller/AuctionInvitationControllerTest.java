package com.tw.auction.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tw.auction.controller.dto.CreateAuctionInvitationRequest;
import com.tw.auction.controller.dto.CreateAuctionInvitationResponse;
import com.tw.auction.usecase.service.AuctionInvitationService;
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

@WebMvcTest(AuctionInvitationController.class)
public class AuctionInvitationControllerTest extends ControllerTestBase {
    private static final String ROOT_PATH = "/auction-invitations";

    @MockBean
    private AuctionInvitationService auctionInvitationService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void should_create_auction_invitations_successful() throws Exception {
        when(auctionInvitationService.create(any())).thenReturn(CreateAuctionInvitationResponse.builder()
                .auctionItemId("auctionItemId").sellerName("张三").build());
        mvc.perform(post(ROOT_PATH)
                .content(objectMapper.writeValueAsString(CreateAuctionInvitationRequest.builder()
                        .auctionItemId("auctionItemId").sellerName("张三").build()))
                .accept(APPLICATION_JSON).contentType(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sellerName", is("张三")))
                .andExpect(jsonPath("$.auctionItemId", is("auctionItemId")));
    }
}
