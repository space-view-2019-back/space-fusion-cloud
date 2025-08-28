package com.ht.cloud.model.vo.exam;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ExamAnalysisQuestionVo {
    /**
     * 题型
     */
    private ExamQuestionTypeEnum questionType;
    /**
     * 题目内容
     */
    private String title;
    /**
     * 正确答案
     */
    private String correctAnswer;
    /**
     * 答案解析
     */
    private String analysis;
    /**
     * 选项分析
     */
    private List<ExamAnalysisOptionVo> analysisOptionVoList;
    /**
     * 正确率
     */
    private BigDecimal correctRate;
    /**
     * 错误率
     */
    private BigDecimal errorRate;
    /**
     * 正确人数
     */
    private Long correctUserCount;
    /**
     * 错误人数
     */
    private Long errorUserCount;

    /**
     * 排序
     */
    private Integer sort;

}
