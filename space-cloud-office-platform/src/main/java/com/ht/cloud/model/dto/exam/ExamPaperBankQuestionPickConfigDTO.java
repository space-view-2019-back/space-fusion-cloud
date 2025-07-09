package com.ht.cloud.model.dto.exam;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;

/**
 * 考试卷题库列表配置
 */
@Data
@Accessors(chain = true)
public class ExamPaperBankQuestionPickConfigDTO {

    /**
     * 题型
     */
    private ExamQuestionTypeEnum questionType;

    /**
     * 数量
     */
    private Long num;

    /**
     * 单题分值
     */
    private BigDecimal onceQuestionScore;

    
}
