package com.sf.schedule.model.dto;

import lombok.Data;

/**
 * 动态表单分组分页查询DTO
 */
@Data
public class DynamicFormGroupPageDTO {
    
    /**
     * 页码
     */
    private Long pageNum = 1L;
    
    /**
     * 页大小
     */
    private Long pageSize = 10L;
    
    /**
     * 分组名称（模糊查询）
     */
    private String groupName;

    /**
     * 系统id
     */
    private Long systemId;
}
