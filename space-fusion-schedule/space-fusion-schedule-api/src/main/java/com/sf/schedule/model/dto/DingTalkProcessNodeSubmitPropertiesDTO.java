package com.sf.schedule.model.dto;

import com.sf.schedule.model.enums.DingTalkActTypeEnum;
import com.sf.schedule.model.enums.DingTalkApprovalTypeEnum;
import com.sf.schedule.model.enums.DingTalkCommonApproverEnum;
import lombok.Data;

import java.util.List;

/**
 * 提交用节点属性DTO（代替散落的显式字段），更贴近原 properties 结构
 */
@Data
public class DingTalkProcessNodeSubmitPropertiesDTO {

	// 审批人/角色配置
	private DingTalkCommonApproverEnum commonApprover;                // SPECIFIED_MEMBER/SELF/ROLE
	private List<String> userList;                // 当 commonApprover = SPECIFIED_MEMBER 时使用
	private List<String> roleList;                // 当 commonApprover = ROLE 时使用

	// 审批方式与类型
	private DingTalkActTypeEnum actType;                       // AND/OR/DEFAULT
	private DingTalkApprovalTypeEnum approvalType;             // MANUAL/AUTO_AGREE/AUTO_REFUSE

	// 提交不携带条件，条件在流程配置阶段已固定
}


