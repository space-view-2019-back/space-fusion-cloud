package com.ht.cloud.model.dto.template;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChangeTemplateOpenStatusDTO {

    /**
     * 主键-int8雪花算法
     */
    @NotNull
    private Long id;

    /**
     * 对外开放API
     */
    private boolean openApi;

}