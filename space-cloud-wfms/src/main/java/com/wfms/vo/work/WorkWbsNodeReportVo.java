package com.wfms.vo.work;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.entity.BProcessNode;
import com.wfms.util.TimeNumberConverUtil;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class WorkWbsNodeReportVo {

    @ApiModelProperty(value = "序号")
    private String seqNo;

    @ApiModelProperty(value = "任务名称")
    private String taskName;

    @ApiModelProperty(value = "专业组集合")
    private List<String> techGroupList = new ArrayList<>();

    @ApiModelProperty(value = "专业组集合", hidden = true)
    @JsonIgnore
    private Set<String> techGroupSet = new HashSet<>();

    @ApiModelProperty(value = "最早开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime firstStartTime;

    @ApiModelProperty(value = "最早完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime firstEndTime;

    @ApiModelProperty(value = "最晚开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastStartTime;

    @ApiModelProperty(value = "最晚完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastEndTime;

    @ApiModelProperty(value = "实际开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    @ApiModelProperty(value = "实际完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    @ApiModelProperty(value = "实际工期")
    private BigDecimal workTime = BigDecimal.ZERO;

    @ApiModelProperty(value = "完成时间偏差")
    private BigDecimal workTimeOffset = BigDecimal.ZERO;

    @ApiModelProperty(value = "计划工期（小时）")
    private BigDecimal plannedWorkDuration;

    @ApiModelProperty(value = "实际工期与计划工期偏差百分比（%）")
    private BigDecimal workDurationDeviationPercent;

    @ApiModelProperty(value = "实际工期与计划工期偏差是否超出±20%（超出时前端将单元格标为紫色）")
    private Boolean workDurationDeviationWarning = Boolean.FALSE;

    @JsonIgnore
    private Integer workTimeMinutes = 0;    // 中间计算用分钟

    @JsonIgnore
    private Integer workTimeOffsetMinutes = 0;  // 中间计算用分钟

    @ApiModelProperty(value = "参与人员名单")
    private List<String> handeUserList = new ArrayList<>();

    @ApiModelProperty(value = "参与人员名单", hidden = true)
    @JsonIgnore
    private Set<String> handeUserSet = new HashSet<>();

    @ApiModelProperty(value = "子节点详情")
    private List<WorkWbsNodeReportVo> children = new ArrayList<>();

    public WorkWbsNodeReportVo(String seqNo, BProcessNode processNode) {
        this(seqNo, StrUtil.EMPTY);
        putProcessNode(processNode);
    }

    public WorkWbsNodeReportVo(Integer seqNo) {
        this.seqNo = seqNo.toString();
    }

    public WorkWbsNodeReportVo(String seqNo, String taskName) {
        this.seqNo = seqNo;
        this.taskName = taskName;
    }

    public void appendChildren(WorkWbsNodeReportVo reportVo) {
        children.add(reportVo);
        techGroupSet.addAll(reportVo.getTechGroupSet());
    }

    public void putProcessNode(BProcessNode processNode) {
        this.taskName = processNode.getName();
        this.firstEndTime = processNode.getScheduledEndTime();
        this.firstStartTime = processNode.getScheduledStartTime();
        this.lastEndTime = processNode.getScheduledLastEndTime();
        this.lastStartTime = processNode.getScheduledLastStartTime();
        this.endTime = processNode.getActualEndTime();
        this.startTime = processNode.getActualStartTime();
        // 计划工期（分钟转小时）
        if (ObjectUtil.isNotNull(processNode.getWorkDuration())) {
            this.plannedWorkDuration = TimeNumberConverUtil.minutesConvertToHours(processNode.getWorkDuration());
        }

        if (ObjectUtil.isNotNull(processNode.getActualWorkDuration())) {
            // 中间计算用分钟
            this.workTimeMinutes = processNode.getActualWorkDuration();
            this.workTimeOffsetMinutes = processNode.getActualWorkDuration() - processNode.getWorkDuration();

            // 最终展示用小时（保持原字段名）
            this.workTime = TimeNumberConverUtil.minutesConvertToHours(workTimeMinutes);
            this.workTimeOffset = TimeNumberConverUtil.minutesConvertToHours(workTimeOffsetMinutes);

            // 实际工期与计划工期偏差百分比，分母为0时赋null
            if (ObjectUtil.isNotNull(processNode.getWorkDuration()) && processNode.getWorkDuration() != 0) {
                BigDecimal actual = new BigDecimal(processNode.getActualWorkDuration());
                BigDecimal planned = new BigDecimal(processNode.getWorkDuration());
                this.workDurationDeviationPercent = actual.subtract(planned)
                        .divide(planned, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                        .setScale(2, RoundingMode.HALF_UP);
                if (this.workDurationDeviationPercent.abs().compareTo(new BigDecimal("20")) > 0) {
                    this.workDurationDeviationWarning = Boolean.TRUE;
                }
            }
        }

        if (ObjectUtil.isNotNull(processNode.getHandleUserId())) {
            techGroupSet.add(processNode.getTechGroup());
            techGroupList.add(processNode.getTechGroup());

            handeUserSet.add(processNode.getHandleUser());
            handeUserList.add(processNode.getHandleUser());
        } else {
            techGroupSet.add(SystemGlobalConstant.UN_ASSIGN);
            techGroupList.add(SystemGlobalConstant.UN_ASSIGN);

            handeUserSet.add(SystemGlobalConstant.UN_ASSIGN);
            handeUserList.add(SystemGlobalConstant.UN_ASSIGN);
        }
    }

    public void calcChildren() {
        if (CollectionUtil.isNotEmpty(children)) {
            WorkWbsNodeReportVo firstVo = children.get(0), lastVo = children.get(children.size() - 1);

            this.firstEndTime = lastVo.getLastEndTime();
            this.firstStartTime = firstVo.getFirstStartTime();

            this.lastEndTime = lastVo.getLastEndTime();
            this.lastStartTime = firstVo.getLastStartTime();
            this.endTime = lastVo.getEndTime();
            this.startTime = firstVo.getStartTime();
//            this.workTime = (int)children.stream().mapToInt(WorkWbsNodeReportVo::getWorkTime).count();
//            this.workTimeOffset =  (int)children.stream().mapToInt(WorkWbsNodeReportVo::getWorkTimeOffset).count();
            children.forEach(childrenInfo -> {
                // 分钟累加
                this.workTimeMinutes += childrenInfo.getWorkTimeMinutes();
                this.workTimeOffsetMinutes += childrenInfo.getWorkTimeOffsetMinutes();

                // 转换为小时
                this.workTime = TimeNumberConverUtil.minutesConvertToHours(this.workTimeMinutes);
                this.workTimeOffset = TimeNumberConverUtil.minutesConvertToHours(this.workTimeOffsetMinutes);
                this.techGroupSet.addAll(childrenInfo.getTechGroupSet());
                this.handeUserSet.addAll(childrenInfo.getHandeUserSet());
            });
        }
        techGroupList = techGroupSet.stream().filter(Objects::nonNull).sorted().collect(Collectors.toList());
        handeUserList = handeUserSet.stream().filter(Objects::nonNull).sorted().collect(Collectors.toList());

    }

    public String appendSeqNo(Integer seqNo) {
        return getSeqNo() + StrUtil.DOT + seqNo;
    }

}
