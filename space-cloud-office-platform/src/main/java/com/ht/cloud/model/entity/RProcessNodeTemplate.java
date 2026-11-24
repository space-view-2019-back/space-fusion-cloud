package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;

import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.enums.SfNodeInputEnum;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * <p>
 *
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_process_node_template")
public class RProcessNodeTemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 模板ID
     */
    private Long templateId;

    /**
     * 节点名称
     */
    private String nodeName;

    /**
     * 节点类型：	0-提交者	1-审批人（单选）2-审批人（多选 )	3-审批人（默认单）
     */
    private SfNodeInputEnum nodeType;

    /**
     * 审批类型：0-会签 1-或签
     */
    private SfNodeApplyEnum applyType;

    /**
     * 序号
     */
    private Integer sequence;

    /**
     * 是否必填
     */
    private Boolean required;

    /**
     * 默认审批人用户ID[Json]
     */
    private String userIds;

    /**
     * 节点确认信息[Json]
     */
    private String confirmInfo;

    /**
     * 用户审批来源
     */
    private String applyKey;

    /**
     * 自动审批
     */
    private Boolean autoApply;

    /**
     * 分组KEY
     */
    private Integer groupKey;

}
