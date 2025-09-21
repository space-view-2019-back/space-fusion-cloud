package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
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
 * @since 2023-03-22
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BParamReport implements Serializable {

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
     * 报表名称
     */
    private String reportName;

    /**
     * 报表内容
     */
    private String reportContent;

    /**
     * 查询MD5
     */
    private String reportMd5;

    /**
     * 创建人
     */
    private Long createUserId;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 权限类型
     */
    private ReportPermissionTypeEnum permissionType;

    private String permissionInfo;

    /**
     * 查询条件
     */
    private String reportCondition;

    /**
     * 卫星ID
     */
    private Long satelliteId;


    /**
     * 创建人
     */
    private Long updateUserId;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime updateTime;


}
