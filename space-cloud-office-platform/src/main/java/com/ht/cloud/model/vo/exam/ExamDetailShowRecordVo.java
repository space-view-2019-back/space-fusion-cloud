package com.ht.cloud.model.vo.exam;

import com.ht.cloud.model.entity.BExamRecord;
import com.ht.cloud.model.entity.BExamTask;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 我的题库，题库分页列表
 */
@Data
public class ExamDetailShowRecordVo extends BExamRecord {
    /**
     * 答题记录
     */
    private List<ExamDetailShowAnswerRecordVo> answerRecordVoList;
}
