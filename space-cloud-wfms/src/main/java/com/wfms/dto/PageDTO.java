package com.wfms.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class PageDTO {

    /**
     * 每页大小
     */
    @ApiModelProperty(value = "每页大小", required = true, example = "10")
    protected long size = 10;

    /**
     * 当前页
     */
    @ApiModelProperty(value = "当前页", required = true, example = "1")
    protected long current = 1;
}
