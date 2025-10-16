package com.sf.form.model.vo;

import com.sf.form.model.entity.BProcessNodeApprovalRecord;
import com.sf.form.model.enums.ProcessApprovalStatusEnum;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import com.sf.form.enums.BusNodeApprovalStatusEnum;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 流程审批返回VO
 * 用于前端显示审批流程信息
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessApprovalVO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 业务类型
     */
    private ProcessBusTypeEnum busType;

    /**
     * 业务类型描述
     */
    private String busTypeDesc;

    /**
     * 关联业务ID
     */
    private Long refId;

    /**
     * 流程实例ID
     */
    private String processInstanceId;

    /**
     * 审批状态
     */
    private ProcessApprovalStatusEnum status;

    /**
     * 状态描述
     */
    private String statusDesc;

    /**
     * 业务节点审批状态
     */
    private BusNodeApprovalStatusEnum busNodeApprovalStatus;

    /**
     * refInfo解析后的数据（用于前端回显）
     */
    private Map<String, Object> refData;

    /**
     * 表单设计JSON（用于前端展示）
     */
    private String formDesignJson;

    /**
     * 表单数据JSON（用于前端展示）
     */
    private String formDataJson;

    /**
     * 申请理由
     */
    private String reason;

    /**
     * 紧急程度
     */
    private Integer urgencyLevel;

    /**
     * 紧急程度描述
     */
    private String urgencyLevelDesc;

    /**
     * 创建人信息
     */
    private UserSimpleInfo createUser;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 最后更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 当前处理节点名称
     */
    private String currentNodeName;

    /**
     * 当前任务ID
     */
    private String currentTaskId;

    /**
     * 当前节点BPMN ID
     */
    private String currentBpmnNodeId;

    /**
     * 当前待处理人员列表
     */
    private List<UserSimpleInfo> currentApprovers;

    /**
     * 审批历史记录
     */
    private List<ApprovalHistoryVO> approvalHistory;

    /**
     * 流程图URL（可选）
     */
    private String processImageUrl;

    /**
     * 是否可以撤销
     */
    private Boolean canCancel;

    /**
     * 是否可以操作（当前用户是否为待处理人）
     */
    private Boolean canOperate;

    /**
     * 可执行的操作列表
     */
    private List<String> availableOperations;

    /**
     * 抄送人员列表
     */
    private List<UserSimpleInfo> ccUsers;

    /**
     * 附件列表
     */
    private List<String> attachments;

    /**
     * 自定义扩展数据
     */
    private Map<String, Object> extData;

    /**
     * 提交的流程节点信息
     */
    private String submitProcessNodeInfo;

    /**
     * 节点执行状态列表
     */
    private List<ProcessNodeApprovalRecordVO> processNodeApprovalRecordVoList;

    /**
     * 用户简单信息内部类
     */
    @Data
    @Accessors(chain = true)
    public static class UserSimpleInfo {
        private Long userId;
        private String username;
        private String realName;
        private String avatar;
        private String departmentName;
        private String positionName;
    }

    /**
     * 审批历史记录内部类
     */
    @Data
    @Accessors(chain = true)
    public static class ApprovalHistoryVO {
        /**
         * 任务ID
         */
        private String taskId;

        /**
         * BPMN节点ID（节点定义ID）
         */
        private String bpmnNodeId;

        /**
         * 节点名称
         */
        private String nodeName;

        /**
         * 处理人信息
         */
        private UserSimpleInfo handler;

        /**
         * 操作类型
         */
        private String operationType;

        /**
         * 操作类型描述
         */
        private String operationTypeDesc;

        /**
         * 处理意见
         */
        private String comment;

        /**
         * 处理时间
         */
        private LocalDateTime handleTime;

        /**
         * 耗时（分钟）
         */
        private Long duration;

        /**
         * 是否通过
         */
        private Boolean approved;

        /**
         * 业务节点审批状态
         */
        private BusNodeApprovalStatusEnum busNodeApprovalStatus;

        /**
         * 附件列表
         */
        private List<String> attachments;
    }

    /**
     * 流程节点执行状态内部类
     */
    @Data
    @Accessors(chain = true)
    public static class ProcessNodeExecutionVO {
        /**
         * 钉钉节点ID
         */
        private String dingTalkNodeId;

        /**
         * 钉钉节点名称
         */
        private String dingTalkNodeName;

        /**
         * 钉钉节点类型
         */
        private String dingTalkNodeType;

        /**
         * BPMN节点ID
         */
        private String bpmnNodeId;

        /**
         * 执行状态
         */
        private ProcessNodeExecutionStatusEnum executionStatus;

        /**
         * 审批状态
         */
        private BusNodeApprovalStatusEnum approvalStatus;

        /**
         * 是否为当前节点
         */
        private Boolean isCurrentNode;

        /**
         * 处理人
         */
        private String handler;

        /**
         * 处理时间
         */
        private LocalDateTime handleTime;

        /**
         * 处理意见
         */
        private String comment;
    }

    /**
     * 流程节点执行状态枚举
     */
    public enum ProcessNodeExecutionStatusEnum {
        NOT_STARTED("NOT_STARTED", "未开始"),
        PROCESSING("PROCESSING", "处理中"),
        COMPLETED("COMPLETED", "已完成"),
        SKIPPED("SKIPPED", "已跳过");

        private final String status;
        private final String desc;

        ProcessNodeExecutionStatusEnum(String status, String desc) {
            this.status = status;
            this.desc = desc;
        }

        public String getStatus() {
            return status;
        }

        public String getDesc() {
            return desc;
        }
    }
} 