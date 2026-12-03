package com.tw.auction.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tw.auction.controller.dto.CreateBidingRequest;
import com.tw.auction.usecase.service.BidingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.mockito.Mockito.doNothing;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BidingController.class)
public class BidControllerTest extends ControllerTestBase {
    private static final String ROOT_PATH = "/auction-invitations/1/biding";

    @MockBean
    private BidingService bidingService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void should_create_biding_successful() throws Exception {
        CreateBidingRequest bidingRequest = CreateBidingRequest.builder()
                .bidMultiplier(2).build();
        doNothing().when(bidingService).bid("001", "1",bidingRequest);
        mvc.perform(post(ROOT_PATH)
                .content(objectMapper.writeValueAsString(CreateBidingRequest.builder()
                        .bidMultiplier(2).build()))
                .param("userId", "001")
                .accept(APPLICATION_JSON).contentType(APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void should_threw_validate_parameter_exception_when_biding_times_invalid() throws Exception {
        mvc.perform(post(ROOT_PATH)
                .content("{\"bidMultiplier\":\"0\"}")
                .param("userId", "001")
                .accept(APPLICATION_JSON).contentType(APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }
}
