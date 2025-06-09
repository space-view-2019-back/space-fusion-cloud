package com.ht.cloud.model.dto.exam;

import lombok.Data;

/**
 * 考试题目导入数据传输对象
 */
@Data
public class ExamQuestionImportDTO {
    /**
     * 题目类型
     */
    private String type;
    
    /**
     * 题目标题
     */
    private String title;
    
    /**
     * 题目答案
     */
    private String answer;
    
    /**
     * 答案关键字
     */
    private String answerKeywords;
    
    /**
     * 答案解析
     */
    private String analysis;
    
    /**
     * 评分方式
     */
    private String scoreType;
    
    /**
     * 问答题上传附件
     */
    private String attachment;
    
    /**
     * 选项A
     */
    private String optionA;
    
    /**
     * 选项B
     */
    private String optionB;
    
    /**
     * 选项C
     */
    private String optionC;
    
    /**
     * 选项D
     */
    private String optionD;
} 