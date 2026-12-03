package com.tw.auction.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tw.auction.controller.dto.CreateBidingRequisitionRequest;
import com.tw.auction.controller.dto.CreateBidingRequisitionResponse;
import com.tw.auction.controller.dto.GetBidingRequisitionResponse;
import com.tw.auction.infrastructure.entity.BidingRequisition;
import com.tw.auction.usecase.service.BidingRequisitionService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BidingRequisitionController.class)
public class BidingRequisitionControllerTest extends ControllerTestBase {
    private static final String ROOT_PATH = "/auction-invitations/1/biding-requests";

    @MockBean
    private BidingRequisitionService bidingRequisitionService;

    @Autowired
    private ObjectMapper objectMapper;

    @Captor
    private ArgumentCaptor<CreateBidingRequisitionRequest> bidingRequisitionRequest;

    @Captor
    private ArgumentCaptor<String> userIdCaptor;

    @Captor
    private ArgumentCaptor<String> invitationIdCaptor;

    @Test
    void should_create_biding_requisition_successful() throws Exception {
        when(bidingRequisitionService.create(userIdCaptor.capture(), invitationIdCaptor.capture(), bidingRequisitionRequest.capture())).thenReturn(CreateBidingRequisitionResponse.builder()
                .invitationId("1").userId("001").bidderTel("123").build());
        mvc.perform(post(ROOT_PATH)
                .content(objectMapper.writeValueAsString(CreateBidingRequisitionRequest.builder()
                        .bidderTel("123").build()))
                .param("userId", "001")
                .accept(APPLICATION_JSON).contentType(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bidderTel", is("123")))
                .andExpect(jsonPath("$.userId", is(userIdCaptor.getValue())))
                .andExpect(jsonPath("$.invitationId", is(invitationIdCaptor.getValue())));

    }

    @Test
    void should_throw_invalid_parameter_when_bidderTel_is_null() throws Exception {
        mvc.perform(post(ROOT_PATH)
                .content(objectMapper.writeValueAsString(CreateBidingRequisitionRequest.builder().build()))
                .param("userId", "001")
                .accept(APPLICATION_JSON).contentType(APPLICATION_JSON))
                .andExpect(status().isBadRequest()).andReturn();
    }

    @Test
    void should_throw_auction_expired_exception_when_auction_invitation_status_is_SOLD() throws Exception {
        mvc.perform(post(ROOT_PATH)
                .content(objectMapper.writeValueAsString(CreateBidingRequisitionRequest.builder().build()))
                .param("userId", "001")
                .accept(APPLICATION_JSON).contentType(APPLICATION_JSON))
                .andExpect(status().isBadRequest()).andReturn();
    }
    @Test
    void should_get_biding_requisition_by_id() throws Exception {
        when(bidingRequisitionService.findById(100L)).thenReturn(GetBidingRequisitionResponse.builder().bidderTel("123").build());
        mvc.perform(get(ROOT_PATH + "/100")
                .accept(APPLICATION_JSON).contentType(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bidderTel", is("123")));
    }
}
