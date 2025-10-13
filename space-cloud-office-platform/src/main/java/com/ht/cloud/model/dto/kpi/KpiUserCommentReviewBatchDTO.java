package com.ht.cloud.model.dto.kpi;

import cn.hutool.core.util.StrUtil;
import com.ht.cloud.enums.KpiUserCommentReviewTypeEnum;
import com.sf.core.exception.InvalidParamException;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * KPI指标数据传输对象
 */
@Data
public class KpiUserCommentReviewBatchDTO {

    /**
     * 明细记录ID List
     */
    @NotEmpty(message = "明细记录ID List不能为空")
    private List<Long> idList;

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