package com.wfms.vo.node;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.bo.node.ProcessNodeInfo;
import com.wfms.dto.process.ProcessNodeDataDTO;
import com.wfms.entity.SUser;
import com.wfms.enums.ProcessNodeGroupTypeEnum;
import com.wfms.enums.ProcessNodeStatusEnum;
import com.wfms.enums.ProcessNodeTypeEnum;
import com.wfms.enums.ProcessTechGroupTypeEnum;
import com.wfms.util.CommonUtil;
import com.wfms.util.TimeNumberConverUtil;
import com.wfms.vo.process.NodeJoinVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ShowNodePageVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    private Long id;


    /**
     * 节点名称
     */
    private String name;

    /**
     * 流程名称
     */
    private String processName;


    /**
     * 节点类型
     */
    private ProcessNodeTypeEnum nodeType;

    /**
     * 节点状态
     */
    private ProcessNodeStatusEnum nodeStatus;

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
     * 预计工期（小时）
     */
    private BigDecimal workDuration;


    /**
     * 实际开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime actualStartTime;

    /**
     * 实际结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime actualEndTime;

    /**
     * 实际工期（小时）
     */
    private BigDecimal actualWorkDuration;

    /**
     * 责任人(缓存)
     */
    private String handleUser;

    /**
     * 责任人 userId
     */
    private Long handleUserId;

    /**
     * 审核人
     */
    private String applyUser;

    /**
     * 审核人 userId
     */
    private Long applyUserId;

    /**
     * 延迟描述
     */
    private String delayDescription;


    /**
     * 审批描述
     */
    private String description;

    /**
     * 流程ID
     */
    private Long processId;

    public ShowNodePageVo(Long id, String name, ProcessNodeTypeEnum nodeType, ProcessNodeStatusEnum nodeStatus, LocalDateTime scheduledStartTime, LocalDateTime scheduledEndTime, LocalDateTime scheduledLastStartTime, LocalDateTime scheduledLastEndTime, Integer workDuration, LocalDateTime actualStartTime, LocalDateTime actualEndTime, Integer actualWorkDuration, String handleUser, String applyUser, String delayDescription, String description, Long handleUserId, Long applyUserId) {
        this.id = id;
        this.name = name;
        this.nodeType = nodeType;
        this.nodeStatus = nodeStatus;
        this.scheduledStartTime = scheduledStartTime;
        this.scheduledEndTime = scheduledEndTime;
        this.scheduledLastStartTime = scheduledLastStartTime;
        this.scheduledLastEndTime = scheduledLastEndTime;
        this.workDuration = TimeNumberConverUtil.minutesConvertToHours(workDuration);
        this.actualStartTime = actualStartTime;
        this.actualEndTime = actualEndTime;
        this.actualWorkDuration = TimeNumberConverUtil.minutesConvertToHours(actualWorkDuration);
        this.handleUser = handleUser;
        this.applyUser = applyUser;
        this.delayDescription = delayDescription;
        this.description = description;
        this.handleUserId = handleUserId;
        this.applyUserId = applyUserId;
    }
}
