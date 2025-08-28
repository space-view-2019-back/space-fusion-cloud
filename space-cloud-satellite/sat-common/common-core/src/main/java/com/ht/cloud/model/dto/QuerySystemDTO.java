package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QuerySystemDTO {

    /**
     * 系统ID
     */
    @NotNull
    private Long systemId;

}
