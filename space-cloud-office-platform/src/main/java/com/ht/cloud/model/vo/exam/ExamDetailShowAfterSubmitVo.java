package com.ht.cloud.model.vo.exam;

import lombok.Data;

import java.util.List;

/**
 * 我的题库，题库分页列表
 */
@Data
public class ExamDetailShowAfterSubmitVo {

    /**
     * 考试记录
     */
    private ExamDetailShowRecordVo recordVo;


    /**
     * 考试任务
     */
    private ExamDetailShowTaskVo taskVo;


}
