package com.sf.schedule.model.dto;

import com.sf.form.model.dto.DingTalkProcessNodeSubmitPropertiesDTO;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import lombok.Data;

/**
 * 流程节点提交DTO
 * 用于接收前端提交的流程节点数据
 *
 * @author system
 * @since 2025-01-15
 */
@Data
public class BWaveProcessNodeSubmitDTO {

    /**
     * 节点类型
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
     * 节点属性
     */
    private DingTalkProcessNodeSubmitPropertiesDTO properties;

    /**
     * 条件分支信息
     * 如果走的条件分支，需要填写 label+logic+value
     */
    private String condition;
}
