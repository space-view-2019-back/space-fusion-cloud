package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.sf.biz.util.DingDingUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 钉钉审批流程实例
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_ding_process_instances")
public class BDingProcessInstances implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 唯一标识ID，主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 钉钉流程代码
     */
    private String processCode;

    /**
     * 钉钉实例ID
     */
    private String processInstanceId;

    /**
     * 审批实例的标题
     */
    private String title;

    /**
     * 外部业务系统传入的唯一业务ID，用于关联和幂等
     */
    private String businessId;

    /**
     * 审批实例的当前状态 (运行中, 已完成, 已终止等)
     * RUNNING：审批中
     * TERMINATED：已撤销
     * COMPLETED：审批完成
     */
    private String status;

    /**
     * 审批实例的最终结果 (同意, 拒绝等)
     * agree：同意
     *
     * refuse：拒绝
     */
    private String result;

    /**
     * 流程发起人的用户ID
     */
    private String originatorUserId;

    /**
     * 流程发起人所在的部门ID
     */
    private String originatorDeptId;

    /**
     * 流程发起人所在的部门名称
     */
    private String originatorDeptName;

    /**
     * 流程实例的创建时间
     */
    private LocalDateTime createTime;

    /**
     * 流程实例的结束时间
     */
    private LocalDateTime finishTime;

    /**
     * 当前或最终审批人的用户ID列表，以JSON数组格式存储
     */
    private String approverUserIds;

    /**
     * 抄送人的用户ID列表，以JSON数组格式存储
     */
    private String ccUserIds;

    /**
     * 表单内容详情，以JSON对象数组格式存储
     */
    private String formComponentValues;

    /**
     * 审批操作记录，以JSON对象数组格式存储
     */
    private String operationRecords;

    /**
     * 审批任务列表，以JSON对象数组格式存储
     */
    private String tasks;

    /**
     * 业务附带的动作标识
     */
    private String bizAction;

    /**
     * 业务附带的自定义数据
     */
    private String bizData;

    /**
     * 附加的流程实例ID列表，以JSON数组格式存储
     */
    private String attachedProcessInstanceIds;

    /**
     * 对于子流程，关联的主流程实例ID
     */
    private String mainProcessInstanceId;

    @TableField(exist = false)
    private boolean bind;




    public  boolean processCompleted(){
      return   DingDingUtil.PROCESS_STATUS_COMPLETED.equals(getStatus())
                && DingDingUtil.PROCESS_RESULT_AGREE.equals(getResult());
    }


}
