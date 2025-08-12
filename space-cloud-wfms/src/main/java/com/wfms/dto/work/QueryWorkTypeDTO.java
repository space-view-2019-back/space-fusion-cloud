package com.wfms.dto.work;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryWorkTypeDTO {

    @ApiModelProperty(value = "是否进行隐藏或展示查询(true或false)")
    private boolean showHide;

}
