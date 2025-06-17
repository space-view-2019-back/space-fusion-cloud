package com.ht.cloud.model.vo.exam;

import lombok.Data;

import java.util.List;

@Data
public class ExamAnalysisVo {
    /**
     * 考试名称
     */
    private String taskTitle;
    /**
     * 题目分析列表
     */
    private List<ExamAnalysisQuestionVo> analysisQuestionVoList;
    /**
     * 总体分析
     */
    private ExamAnalysisTotalVo analysisTotalVo;
}
