package com.sf.form.model.dto;

import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.enums.ProcessApprovalStatusEnum;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 流程审批查询DTO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessApprovalDetailQueryDTO {
    /**
     * 业务id
     */
    private Long refId;

    /**
     * 审批记录id
     */
    private Long approvalRecordId;

    // 自校验方法
    public void valid() {
        // 两个id必须有一个
        if (refId == null && approvalRecordId == null) {
            throw new InvalidParamException("refId和approvalRecordId不能同时为空");
        }
    }
} 