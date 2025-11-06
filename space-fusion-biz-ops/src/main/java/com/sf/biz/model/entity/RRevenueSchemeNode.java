package com.sf.biz.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.sf.core.model.enums.DeleteFlagEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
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
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_revenue_scheme_node")
public class RRevenueSchemeNode implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 计划ID
     */
    private Long schemeId;

    /**
     * 计划内容
     */
    private String planContent;

    /**
     * 计划结束时间
     */
    private LocalDate endDate;

    /**
     * 计划完成时间
     */
    private LocalDate completeEndDate;

    /**
     * 责任人
     */
    private String responsiblePersonUser;

    /**
     * 责任人ID
     */
    private Long responsiblePersonId;

    /**
     * 附件列表
     */
    private String fileHistoryList;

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
     * 节点金额
     */
    @NotNull
    private BigDecimal nodeAmount;

    /**
     * 节点ID
     */
    private Long nodeId;

    /**
     * 版本ID
     */
    private Long versionId;

    /**
     * 删除标识
     */
    private DeleteFlagEnum delFlag = DeleteFlagEnum.NORMAL;


    public void resetVersion() {
        versionId = IdUtil.getSnowflakeNextId();
    }

}
