package com.ht.cloud.model.vo.exam;

import com.ht.cloud.model.entity.BExamPaper;
import com.ht.cloud.model.entity.BExamQuestionBank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 我的题库，题库分页列表
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExamPaperPageVo extends BExamPaper {

    /**
     * 考试数
     */
    private Long examRecordNum;


}
