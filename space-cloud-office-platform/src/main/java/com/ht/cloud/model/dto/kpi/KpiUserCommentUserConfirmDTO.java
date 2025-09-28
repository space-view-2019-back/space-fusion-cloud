package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.util.StrUtil;
import com.ht.cloud.enums.KpiUserCommentReviewTypeEnum;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.sf.core.exception.InvalidParamException;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * KPI指标数据传输对象
 */
@Data
public class KpiUserCommentUserConfirmDTO {

    /**
     * 明细记录ID
     */
    @NotNull(message = "明细记录ID不能为空")
    private Long id;

    /**
     * 状态：EVALUATED已评估或者USER_DISAGREE被评人有异议
     */
    @NotNull(message = "状态不能为空")
    private KpiUserKpiDetailStatusEnum status;

    /**
     * 校验
     */
    public void valid() {
        // 状态：EVALUATED已评估或者USER_DISAGREE被评人有异议
        if(!status.equals(KpiUserKpiDetailStatusEnum.EVALUATED) && !status.equals(KpiUserKpiDetailStatusEnum.USER_DISAGREE)){
            throw new InvalidParamException("状态只能为已评估或者被评人有异议！");
        }
    }
} 