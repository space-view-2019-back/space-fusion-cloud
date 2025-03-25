package com.sf.basic.model.dto;

import lombok.Data;

@Data
public class ResourceSortDTO {

    /**
     * 移动ID
     */
    private Long srcId;

    /**
     * 目标ID
     */
    private Long tarId;

    /**
     * 移动方向
     * true:上移
     * false:下移
     */
    private Boolean moveDown;

}
