package com.sf.quality.model.vo;

import com.baomidou.mybatisplus.annotation.TableField;
import com.sf.quality.model.enums.ProcessPlanExecutionNodeStatusEnum;
import lombok.Data;

import java.util.List;

@Data
public class WaveProcessPlanExecutionNodeDataPageVO {

    /**
     * 执行实例nodeId
     */
    private Long executionNodeId;

    /**
     * 执行标题
     */
    private String executionTitle;

    /**
     * 节点编码
     */
    private String nodeCode;

    /**
     * 节点名称
     */
    private String nodeName;

    /**
     * 定义名称
     */
    private String definitionName;

    /**
     * 目标表单ID
     */
    private Long targetFormId;

    /**
     * 状态
     */
    private ProcessPlanExecutionNodeStatusEnum status;

    /**
     * 是否开启流程
     */
    private Boolean whetherStartProcess;

    /**
     * 目标表单主表数据主键id
     */
    private Long targetFormDataMainId;

    /**
     * 复核人员列表(json数组)
     */
    private String reviewUserIds;

    /**
     * 批准人员列表(json数组)
     */
    private String approveUserIds;

    /**
     * 表单名称
     */
    @TableField(exist = false)
    private String targetFormName;

    /**
     * 表单是否存在
     */
    @TableField(exist = false)
    private Boolean whetherTargetFormExist = true;

    @TableField(exist = false)
    private List<Long> reviewUserIdList;

    @TableField(exist = false)
    private List<Long> approveUserIdList;

    /**
     * 节点关联表单的表id
     */
    private Long processPlanNodeJoinId;

}
