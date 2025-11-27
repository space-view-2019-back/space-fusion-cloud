package com.sf.schedule.model.dto;

import com.sf.schedule.model.enums.DingTalkNodeTypeEnum;
import lombok.Data;

// 提交侧不再包含条件分支集合

/**
 * 提交审批专用的钉钉流程节点DTO
 * 与运行时结构保持相似：节点基础信息 + propertiesDTO
 */
@Data
public class DingTalkProcessNodeSubmitDTO {

    // 基础信息
    private DingTalkNodeTypeEnum type;
    private String name;
    private String nodeId;
    private String prevId;

    // 节点属性（显式结构化）
    private DingTalkProcessNodeSubmitPropertiesDTO properties;
    
    // 条件分支信息（如果走的条件分支，需要填写 label+logic+value）
    private String condition;

}

