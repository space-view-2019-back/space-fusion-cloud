package com.wfms.entity;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.wfms.bo.node.ProcessNodeInfo;
import com.wfms.dto.process.ProcessNodeDataDTO;
import com.wfms.enums.ProcessNodeGroupTypeEnum;
import com.wfms.enums.ProcessNodeStatusEnum;
import com.wfms.enums.ProcessNodeTypeEnum;
import com.wfms.enums.ProcessTechGroupTypeEnum;
import com.wfms.enums.WorkTypeEnum;
import com.wfms.util.CommonUtil;
import com.wfms.vo.node.ShowNodePageVo;
import com.wfms.vo.process.NodeJoinVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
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
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false, exclude = {"nodeInfo"})
public class BProcessNode implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 流程ID
     */
    private Long processId;


    /**
     * 节点名称
     */
    private String name;

    /**
     * 分组类型
     */
    private ProcessNodeGroupTypeEnum groupType;

    /**
     * 节点类型
     */
    private ProcessNodeTypeEnum nodeType;

    /**
     * 节点状态
     */
    private ProcessNodeStatusEnum nodeStatus;

    /**
     * 责任人ID
     */
    private Long handleUserId;

    /**
     * 责任人(缓存)
     */
    private String handleUser;


    /**
     * 上级ID
     */
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private Long parentId;

    /**
     * 专业组标记，直接缓存
     */
    private ProcessTechGroupTypeEnum techGroupType;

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
    private Integer workDuration;

    /**
     * 实际工期（小时）
     */
    private Integer actualWorkDuration;

    /**
     * 实际开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDateTime actualStartTime;

    /**
     * 实际结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDateTime actualEndTime;

    /**
     * 创建人
     */
    private Long createUserId;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private Long updateUserId;


    /**
     * 更新时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime updateTime;

    /**
     * 审核人
     */
    private Long applyUserId;

    /**
     * 专业组
     */
    private String techGroup;

    /**
     * 专业组ID
     */
    private Long techGroupId;

    /**
     * 接入状态（1 接入 0 不接入）
     */
    private Integer accessStatus;

    /**
     * 延迟描述
     */
    private String delayDescription;


    /**
     * 前置节点
     */
    private Long preNodeId;

    /**
     * 后置节点
     */
    private Long nextNodeId;


    /**
     * 分支ID，这里缓存是为了减少查询次数
     */
    private Long branchId;

    /**
     * 主要存放关联时间段
     */
    private String joinTimeInfo;

    /**
     * 远程审批流程ID
     */
    private Long applyProcessId;

    /**
     * 预计工时（分钟）
     */
    private Long estimateWorkDuration;

    /**
     * 工作类型
     */
    private WorkTypeEnum workType;


    /*============虚拟字段============*/

    /**
     * 描述
     */
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String description;

    @TableField(exist = false)
    private SUser createUser;

    @TableField(exist = false)
    private SUser updateUser;

//    @TableField(exist = false)
//    private SUser handleUser;

    @TableField(exist = false)
    private SUser applyUser;

    @TableField(exist = false)
    private ProcessNodeInfo nodeInfo;

    @TableField(exist = false)
    private Boolean isDelay = Boolean.FALSE;

    @TableField(exist = false)
    private Boolean needUpdate = Boolean.FALSE;

    @TableField(exist = false)
    private List<BProcessNode> childrenProcessNodeList;

    /**
     * 前端ID-int8雪花算法
     */
    @TableField(exist = false)
    private Long fakeId;

    /**
     * 关联流程ID
     */
    @TableField(exist = false)
    private Long joinProcessId;

    public BProcessNode(LocalDateTime scheduledEndTime) {
        this.scheduledEndTime = scheduledEndTime;
        this.scheduledLastEndTime = scheduledEndTime;
        this.scheduledStartTime = scheduledEndTime;
        this.scheduledLastStartTime = scheduledEndTime;
        this.groupType = ProcessNodeGroupTypeEnum.BRANCH;
    }

    public ProcessNodeDataDTO transDTO(Map<Long, List<NodeJoinVo>> processNameMap) {
        ProcessNodeDataDTO dto = new ProcessNodeDataDTO();
        BeanUtil.copyProperties(this, dto);
        dto.setFakeId(IdUtil.getSnowflake().nextId());
        dto.setDutyUserId(this.getHandleUserId());
        dto.setApproveUserId(this.getApplyUserId());
        dto.setApproveUserId(this.getApplyUserId());
        if (processNameMap.containsKey(getId())) {
            dto.setNodeJoinDetail(processNameMap.get(getId()).stream().collect(Collectors.groupingBy(NodeJoinVo::getJoinType)));
        }
        dto.setTechGroup(techGroup);
        dto.setTechGroupId(techGroupId);
        dto.setEstimateWorkDuration(estimateWorkDuration);
        dto.setWorkType(workType);
        return dto;
    }

    public boolean isMainNode() {
        return ObjectUtil.isNull(parentId);
    }


    public boolean isCalcNode() {
        return CommonUtil.isAccess(accessStatus) && !ProcessNodeTypeEnum.MILEPOST.equals(nodeType);
    }

    public boolean equalsId(Long checkId) {
        return id.equals(checkId);
    }

    public BProcessNode(LocalDateTime scheduledStartTime, LocalDateTime scheduledEndTime) {
        this.scheduledStartTime = scheduledStartTime;
        this.scheduledEndTime = scheduledEndTime;
    }

    public ShowNodePageVo transVo(Map<Long, UserBasicInfoVo> userMap) {
        ShowNodePageVo pageVo = new ShowNodePageVo(id, name, nodeType, nodeStatus, scheduledStartTime, scheduledEndTime, scheduledLastStartTime, scheduledLastEndTime, workDuration, actualStartTime, actualEndTime, actualWorkDuration
                , userMap.get(handleUserId).getNickname(), userMap.get(applyUserId).getNickname(), delayDescription, description, handleUserId, applyUserId);
        pageVo.setProcessName(techGroup);
        pageVo.setProcessId(processId);
        return pageVo;
    }

    @Override
    public String toString() {
        return "Node{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", preNodeId=" + preNodeId +
                ", nextNodeId=" + nextNodeId +
                '}';
    }
}
