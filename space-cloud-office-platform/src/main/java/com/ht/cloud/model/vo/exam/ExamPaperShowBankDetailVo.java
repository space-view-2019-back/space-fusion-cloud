package com.ht.cloud.model.vo.exam;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 考试卷显示题库列表
 */
@Data
@Accessors(chain = true)
public class ExamPaperShowBankDetailVo {

    /**
     * 题型
     */
    private ExamQuestionTypeEnum questionType;

    /**
     * 数量
     */
    private Long num;

    
}
