package com.wfms.dto.process;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.wfms.enums.*;
import com.wfms.vo.process.NodeJoinVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ProcessNodeDataDTO {


    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 父级ID
     */
    private Long parentId;

    private Long fakeId;

    /**
     * 节点名称
     */
    private String name;

    /**
     * 专业组标记类型
     */
    private ProcessTechGroupTypeEnum techGroupType;

    /**
     * 流程ID
     */
    @NotNull(message = "流程ID")
    private Long processId;

    private String techGroup;

    /**
     * 分组类型
     */
    @NotNull(message = "分组类型")
    private ProcessNodeGroupTypeEnum groupType;

    /**
     * 预计开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime scheduledStartTime;

    /**
     * 预计结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime scheduledEndTime;

    /**
     * 预计最晚开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime scheduledLastStartTime;

    /**
     * 预计最晚结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime scheduledLastEndTime;

    /**
     * 实际开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime actualStartTime;

    /**
     * 实际结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime actualEndTime;

    /**
     * 更新时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime updateTime;

    /**
     * 节点状态
     */
    private ProcessNodeTypeEnum nodeType;

    /**
     * 节点状态
     */
    private ProcessNodeStatusEnum nodeStatus;

    /**
     * 责任人
     */
    private Long dutyUserId;

    /**
     * 审核用户
     */
    private Long approveUserId;

    /**
     * 预计工期（小时）
     */
    private Long workDuration;

    /**
     * 实际工期
     */
    private Long actualWorkDuration;

    /**
     * 专业组ID
     */
    private Long techGroupId;

    /**
     * 预计工时（分钟）
     */
    private Long estimateWorkDuration;

    /**
     * 工作类型
     */
    private WorkTypeEnum workType;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String delayDescription;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private boolean join;

    /**
     * 子节点
     */
    private List<ProcessNodeDataDTO> children = new ArrayList<>();

    @ApiModelProperty("接入状态（1 接入 0 不接入）")
    private Integer accessStatus;

    @ApiModelProperty("关联详情")
    private Map<NodeJoinType, List<NodeJoinVo>> nodeJoinDetail;

}
