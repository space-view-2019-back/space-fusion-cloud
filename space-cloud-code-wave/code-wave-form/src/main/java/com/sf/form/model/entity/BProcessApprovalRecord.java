package com.sf.form.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.form.model.enums.ProcessApprovalStatusEnum;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 业务流程主表
 * </p>
 *
 * @author Wh
 * @since 2025-09-10
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_process_approval_record")
public class BProcessApprovalRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 业务类型 0 - 低代码业务
     */
    private ProcessBusTypeEnum busType;

    /**
     * 用户原始json
     */
    private String refInfo;

    /**
     * 关联的Flowable流程实例ID。流程启动后由Flowable生成并回填。初始可为空。
     */
    private String processInstanceId;

    /**
     * 审批状态，根据Flowable流程状态更新
     */
    private ProcessApprovalStatusEnum status;

    /**
     * 具体业务的主键id
     */
    private Long refId;

    /**
     * 创建人用户ID
     */
    private Long createBy;

    /**
     * 记录创建时间
     */
    private LocalDateTime createAt;

    /**
     * 记录最后更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 最后更新人用户ID
     */
    private Long updateBy;

    /**
     * 流程完成时间
     */
    private LocalDateTime finishTime;

    /**
     * 当前节点名称
     */
    private String currentNode;

    /**
     * 当前负责人信息(JSON格式文本)
     */
    private String currentAssignee;

    /**
     * 历史审批人信息(JSON格式文本)
     */
    private String historicalAssignees;

    /**
     * 审批编号
     */
    private String approvalNo;

    /**
     * 消息卡片数据
     */
    private String cardDataInfo;

    /**
     * 提交的流程节点信息
     */
    private String submitProcessNodeInfo;

    /**
     * 提交的流程变量信息
     */
    private String submitVariablesInfo;

    /**
     * 系统备注
     */
    private String systemRemark;

    /**
     * 业务id，目前只用于表单定义的id
     */
    private Long busId;

    /**
     * 原流程设计json转换出来的变量信息
     */
    private String originalVariablesInfo;

    /**
     * 提交的流程变量信息(实际提交到流程)
     */
    private String actualSubmitVariablesInfo;
}
