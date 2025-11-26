package com.ht.cloud.model.dto.template;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ChangeTemplateOpenStatusDTO extends QuerySatelliteDTO {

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