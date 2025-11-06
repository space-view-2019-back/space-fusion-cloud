package com.sf.biz.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sf.biz.model.bo.DiffJsonData;
import com.sf.core.model.enums.DeleteFlagEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-10-20
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_revenue_scheme")
public class BRevenueScheme implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 计划名称
     */
    private String schemeName;

    /**
     * 计划开始时间
     */
    private LocalDate schemeStartDate;

    /**
     * 计划完成时间
     */
    private LocalDate schemeEndDate;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 最后更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 最后更新人
     */
    private Long updatedBy;

    /**
     * 项目IDS
     */
    private Long projectId;

    /**
     * 请求ID
     */
    private Long requestId;
    /**
     * 版本ID
     */
    private Long  versionId;

    /**
     * 删除标识
     */
    private DeleteFlagEnum delFlag = DeleteFlagEnum.NORMAL;

    /**
     * 更改JSON
     */
    @TableField(exist = false)
    private  Map<Long, DiffJsonData> diffJsonData = new HashMap<>();

    @TableField(exist = false)
    private List<RRevenueSchemeNode> nodeList = new ArrayList<>();

    public void resetVersion() {
        versionId = IdUtil.getSnowflakeNextId();
    }

    public void resetRequestId() {
        requestId = IdUtil.getSnowflakeNextId();
    }


}
