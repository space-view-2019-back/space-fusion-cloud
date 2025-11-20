package com.sf.quality.model.vo;

import com.baomidou.mybatisplus.annotation.TableField;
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

}
