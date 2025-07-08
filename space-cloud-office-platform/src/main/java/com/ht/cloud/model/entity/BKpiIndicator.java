package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.ht.cloud.enums.KpiVersionTypeEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.EnableStatusEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 指标信息表
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_kpi_indicator")
public class BKpiIndicator implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键，自增唯一标识每个指标
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 指标名称，例如：服务满意度
     */
    private String name;

    /**
     * 指标编号，唯一，例如：KPI001
     */
    private String code;

    /**
     * 指标分类ID，例如：客户服务类、财务类
     */
    private Long categoryId;

    /**
     * 指标性质：定性1 或 定量0
     */
    private Integer type;

    /**
     * 分值范围下限，默认0
     */
    private Integer scoreMin;

    /**
     * 分值范围上限，默认100
     */
    private Integer scoreMax;

    /**
     * 适用范围，部门ID整型数组
     */
    private String deptIds;

    /**
     * 指标说明，描述评分或评估细则
     */
    private String description;

    /**
     * 记录创建时间，默认当前时间戳
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 删除标记
     */
    private DeleteFlagEnum delFlag;

    /**
     * 禁用/启用
     */
    private EnableStatusEnum status;

    /**
     * 版本类型
     */
    private KpiVersionTypeEnum versionType;

    /**
     * 源版本的主键id
     */
    private Long versionSourceId;

    /**
     * 所有分类权重之
     */
    private String hrId;

    @TableField(exist = false)
    private String categoryName;

    @TableField(exist = false)
    private List<String> deptList;
}
