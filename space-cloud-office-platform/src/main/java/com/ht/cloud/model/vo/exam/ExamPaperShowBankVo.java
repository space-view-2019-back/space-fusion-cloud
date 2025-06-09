package com.ht.cloud.model.vo.exam;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.Data;

import java.util.Map;

/**
 * 考试卷显示题库列表
 */
@Data
public class ExamPaperShowBankVo {
    
    /**
     * 题库ID
     */
    private Long id;

    /**
     * 题库名称
     */
    private String examBankName;

    /**
     * 统计数量map
     */
    private Map<ExamQuestionTypeEnum, ExamPaperShowBankDetailVo> examPaperShowBankDetailVoMap = null;
}
