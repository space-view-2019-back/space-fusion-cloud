package com.ht.cloud.model.dto.rule;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QueryApplyLogDTO {

    @NotNull
    private Long versionId;

}
