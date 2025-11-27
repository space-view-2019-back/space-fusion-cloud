package com.sf.schedule.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 动态表单分组VO
 * 用于返回给前端的分组数据
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
public class DynamicFormGroupVO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 分组名称
     */
    private String groupName;

    /**
     * 创建人
     */
    private Long createBy;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private Long updateBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 删除标记：0=正常 1=已删除
     */
    private Integer delFlag;
}
