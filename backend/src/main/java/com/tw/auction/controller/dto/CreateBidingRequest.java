package com.tw.auction.controller.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class CreateBidingRequest {

    @NotNull
    @Min(value = 1, message = "The bid multiplier must be greater than 0")
    private Integer bidMultiplier;

}
