package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.util.StrUtil;
import com.ht.cloud.enums.KpiCommentSubmitTypeEnum;
import com.ht.cloud.enums.KpiUserCommentReviewTypeEnum;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.sf.core.exception.InvalidParamException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * KPI指标数据传输对象
 */
@Data
public class KpiUserCommentReviewDTO {

    /**
     * 明细记录ID
     */
    @NotNull(message = "明细记录ID不能为空")
    private Long id;

    /**
     * 复核方式
     */
    @NotNull(message = "复核方式不能为空")
    private KpiUserCommentReviewTypeEnum reviewType;

    /**
     * 复核等级
     */
    private String reviewLevel;

    /**
     * 校验
     */
    public void valid() {
        if(KpiUserCommentReviewTypeEnum.MODIFY_GRADE.equals(reviewType)){
            if(StrUtil.isBlank(reviewLevel)){
                throw new InvalidParamException("复核等级不能为空");
            }
        }
    }
} 