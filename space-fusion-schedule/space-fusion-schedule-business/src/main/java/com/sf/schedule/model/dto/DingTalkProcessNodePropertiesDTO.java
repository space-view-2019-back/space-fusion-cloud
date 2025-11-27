package com.sf.schedule.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sf.form.model.enums.DingTalkActTypeEnum;
import com.sf.form.model.enums.DingTalkApprovalTypeEnum;
import com.sf.form.model.enums.DingTalkCommonApproverEnum;
import com.sf.schedule.model.enums.WaveProcessRoleSourceEnum;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 钉钉流程节点属性DTO
 * 替代原来的 Map<String, Object> properties
 *
 * @author system
 * @since 2025-01-15
 */
@Data
public class DingTalkProcessNodePropertiesDTO {

    /**
     * 用户列表（用于start节点和approver节点）
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<String> userList;

    /**
     * 角色列表来源
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private WaveProcessRoleSourceEnum roleSource;

    /**
     * 角色列表（用于approver节点）
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<String> roleList;

    /**
     * 条件列表（用于condition节点）
     * 二维数组结构：外层List表示OR关系，内层List表示AND关系
     */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private List<List<DingTalkConditionDTO>> conditions;

    /**
     * 审批人类型（用于approver节点）：SPECIFIED_MEMBER, SELF, ROLE
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private DingTalkCommonApproverEnum commonApprover;

    /**
     * 审批人类型（用于notifier节点）：SPECIFIED_MEMBER, ROLE
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<DingTalkCommonApproverEnum> commonNotifier;

    /**
     * 审批方式（用于approver节点）：AND, OR
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private DingTalkActTypeEnum actType;

    /**
     * 审批类型（用于approver节点）：MANUAL, AUTO_AGREE, AUTO_REFUSE
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private DingTalkApprovalTypeEnum approvalType;

    /**
     * 判断是否有用户列表
     */
    public boolean hasUserList() {
        return userList != null && !userList.isEmpty();
    }

    /**
     * 判断是否有条件
     */
    public boolean hasConditions() {
        return conditions != null && !conditions.isEmpty();
    }

    /**
     * 获取用户列表，如果为null则返回空列表
     */
    public List<String> getUserList() {
        if (userList == null) {
            userList = new ArrayList<>();
        }
        return userList;
    }

    /**
     * 获取条件列表，如果为null则返回空列表
     */
    public List<List<DingTalkConditionDTO>> getConditions() {
        if (conditions == null) {
            conditions = new ArrayList<>();
        }
        return conditions;
    }
}

