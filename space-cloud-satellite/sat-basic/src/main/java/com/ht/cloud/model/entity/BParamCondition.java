package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.ReportConditionTypeEnum;
import com.ht.cloud.model.enums.ReportPermissionTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wang
 * @since 2023-03-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BParamCondition implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 专业组
     */
    private Long roleGroup;

    /**
     * 条件名称
     */
    private String conditionName;

    /**
     * 条件类型：
     * 1.单星
     * 2.当星所属星座
     */
    private ReportConditionTypeEnum conditionType;

    private String permissionInfo;

    /**
     * 创建人
     */
    private Long createUserId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 权限类型
     */
    private ReportPermissionTypeEnum permissionType;

    /**
     * 查询内容
     */
    private String conditionContent;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 更新人
     */
    private Long updateUserId;


}
