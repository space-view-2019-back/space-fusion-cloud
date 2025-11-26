package com.sf.biz.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.sf.core.model.enums.DeleteFlagEnum;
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
 * @since 2025-10-24
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_receivable_scheme_node")
public class RReceivableSchemeNode implements Serializable {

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
     * 项目ID
     */
    private Long projectId;

    /**
     * 合同ID
     */
    private Long contractId;

    /**
     * 合同节点ID
     */
    private Long contractNodeId;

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
     * 版本ID
     */
    private Long versionId;

    /**
     * 删除标识(1 删除 0 正常)
     */
    private DeleteFlagEnum delFlag;

    /*==============虚拟字段，便于审批查询===============*/

    /**
     * 节点名称
     */
    @TableField(exist = false)
    private BigDecimal nodeAmount;

    /**
     * 节点名称
     */
    @TableField(exist = false)
    private String nodeName;

    /**
     * 计划时间
     */
    @TableField(exist = false)
    private LocalDate plannedDate;

    /**
     * 合同编号
     */
    @TableField(exist = false)
    private String contractNumber;

    /**
     * 项目编号
     */
    @TableField(exist = false)
    private String projectNumber;


    public void resetVersion() {
        versionId = IdUtil.getSnowflakeNextId();
    }
}
