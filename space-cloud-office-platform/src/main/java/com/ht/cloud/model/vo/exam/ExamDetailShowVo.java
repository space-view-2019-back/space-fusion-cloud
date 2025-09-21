package com.ht.cloud.model.vo.exam;

import com.ht.cloud.model.entity.BExamTask;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 我的题库，题库分页列表
 */
@Data
public class ExamDetailShowVo {

    /**
     * 考试记录
     */
    private List<ExamDetailShowRecordVo> recordVoList;


    /**
     * 考试任务
     */
    private ExamDetailShowTaskVo taskVo;

    /**
     * 用户补考次数
     */
    private Long userRepeatExamCount;
}
