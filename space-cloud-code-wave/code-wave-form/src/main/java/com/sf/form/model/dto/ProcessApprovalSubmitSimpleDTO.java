package com.sf.form.model.dto;

import com.sf.form.model.enums.ProcessBusTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 提起审批专用的精简提交DTO
 * 仅包含必要的标识和精简后的流程节点配置
 */
@Data
@Accessors(chain = true)
public class ProcessApprovalSubmitSimpleDTO {

    @NotNull(message = "业务类型不能为空")
    private ProcessBusTypeEnum busType;

    @NotNull(message = "关联业务ID不能为空")
    private Long refId;

    // 可选：申请理由、紧急程度、抄送、草稿
    private String reason;
    private Integer urgencyLevel = 1;
    private List<Long> ccUserIds;
    private Boolean isDraft = false;

    // 当前用户ID（必填）
    @NotNull(message = "当前用户ID不能为空")
    private Long currentUserId;

    // 引用信息JSON（必传，用于前端展示）
    @NotNull(message = "引用信息不能为空")
    private String refInfo;

    // 精简后的钉钉流程节点配置
    private DingTalkProcessNodeSubmitDTO processNodeConfig;
}

