package com.sf.core.model.bo.sys;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QuerySystemDTO {

    /**
     * 系统ID
     */
    @NotNull
    private Long systemId;

    private Long loginId;

}
