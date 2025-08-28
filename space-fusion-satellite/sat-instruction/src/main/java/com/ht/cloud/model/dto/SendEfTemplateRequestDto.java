package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class SendEfTemplateRequestDto {
    /**
     * 申请ID，8511 填写,用于回调申请结果通知给8511
     */
    @NotNull
    private Long applicationId;

    @NotBlank
    private String description;

    @NotEmpty
    private List<SendEfTemplateRequestDtlDto> templateDetailList;

}