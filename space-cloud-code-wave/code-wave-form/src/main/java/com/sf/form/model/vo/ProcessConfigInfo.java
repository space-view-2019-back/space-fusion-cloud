package com.sf.form.model.vo;

import com.sf.form.model.entity.BProcessDefinition;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 流程配置信息VO
 * 包含流程定义和最新已发布版本的信息
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessConfigInfo {
    
    /**
     * 流程定义信息
     */
    private BProcessDefinition processDefinition;
    
    /**
     * 最新已发布版本信息
     */
    private ProcessVersionVO latestPublishedVersion;
    
    /**
     * 是否有已发布的版本
     */
    private Boolean hasPublishedVersion;
    
    /**
     * 流程定义键（用于Flowable）
     */
    private String processDefinitionKey;
    
    /**
     * BPMN XML内容
     */
    private String bpmnXml;
    
    /**
     * 流程JSON内容（钉钉格式）
     */
    private String processJson;
}
