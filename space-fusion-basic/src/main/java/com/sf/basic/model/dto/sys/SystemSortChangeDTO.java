package com.sf.basic.model.dto.sys;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SystemSortChangeDTO {

    /**
     * id
     */
    @NotNull
    private Long id;

    /**
     *  是否上移
     */
    @NotNull
    private boolean up;

}
