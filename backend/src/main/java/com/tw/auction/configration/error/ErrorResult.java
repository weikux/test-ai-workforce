package com.tw.auction.configration.error;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResult {

    @ApiModelProperty(example = "INCORRECT_INPUT")
    @JsonProperty("error_code")
    private String errorCode;

    @ApiModelProperty(example = "输入不正确")
    private String message;

    public ErrorResult(ErrorCode errorCode, String message) {
        this.errorCode = errorCode.getValue();
        this.message = message;
    }
}
