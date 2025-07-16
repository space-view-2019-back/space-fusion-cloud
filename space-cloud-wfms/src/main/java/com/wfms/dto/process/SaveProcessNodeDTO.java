package com.wfms.dto.process;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.enums.ProcessNodeGroupTypeEnum;
import com.wfms.enums.ProcessNodeTypeEnum;
import com.wfms.enums.ProcessTechGroupTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SaveProcessNodeDTO {
    /**
     * 前端ID-int8雪花算法
     */
    @ApiModelProperty(value = "fakeId")
    @NotNull(message = "fakeId")
    private Long fakeId;

    /**
     * 父级ID
     */
    private Long parentId;

    /**
     * 上一个节点的ID
     */
    private Long preNodeId;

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

    @NotNull(message = "流程时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime processTime;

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
     * 流程节点类型
     */
    private ProcessNodeTypeEnum nodeType;

    /**
     * 责任人
     */
    private Long dutyUserId;

    /**
     * 审核用户
     */
    private Long approveUserId;

    /**
     * 子节点
     */
    private List<SaveProcessNodeDTO> children = new ArrayList<>();

}
