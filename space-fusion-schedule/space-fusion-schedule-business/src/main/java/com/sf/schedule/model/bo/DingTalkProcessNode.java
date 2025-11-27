package com.sf.schedule.model.bo;

import com.sf.schedule.model.dto.DingTalkProcessNodePropertiesDTO;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 钉钉流程节点BO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class DingTalkProcessNode {

    /**
     * 节点类型：start, approver, route, condition, notifier
     */
    private DingTalkNodeTypeEnum type;

    /**
     * 节点名称
     */
    private String name;

    /**
     * 节点ID
     */
    private String nodeId;

    /**
     * 前一个节点ID
     */
    private String prevId;

    /**
     * 是否默认名称
     */
    private Boolean isDefaultName;

    /**
     * 是否默认条件
     */
    private Boolean isdefault;

    /**
     * 节点属性
     */
    private DingTalkProcessNodePropertiesDTO properties;

    /**
     * 子节点
     */
    private DingTalkProcessNode childNode;

    /**
     * 条件节点列表（用于route类型节点）
     */
    private List<DingTalkProcessNode> conditionNodes;
} 