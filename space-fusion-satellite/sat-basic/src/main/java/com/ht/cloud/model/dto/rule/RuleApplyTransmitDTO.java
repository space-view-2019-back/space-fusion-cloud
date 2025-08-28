package com.ht.cloud.model.dto.rule;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RuleApplyTransmitDTO {

    @NotNull
    private Long transmitUserId;

    @NotNull
    private Long versionId;

    private String description;

}
