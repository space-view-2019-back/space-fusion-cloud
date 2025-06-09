package com.ht.cloud.model.vo.exam;

import com.ht.cloud.model.entity.BExamQuestionBank;
import com.ht.cloud.model.entity.BMeeting;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 我的题库，题库分页列表
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExamQuestionBankPageVo extends BExamQuestionBank {

    /**
     * 试卷数
     */
    private Long paperNum;

    /**
     * 题目数量
     */
    private Long questionNum;

}
