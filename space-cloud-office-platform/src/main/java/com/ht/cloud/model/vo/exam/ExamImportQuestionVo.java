package com.ht.cloud.model.vo.exam;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.Data;

/**
 * 考试题目导入后的响应对象
 */
@Data
public class ExamImportQuestionVo {
    /**
     * 题目类型
     */
    private ExamQuestionTypeEnum type;
    
    /**
     * 题目标题
     */
    private String title;
    
    /**
     * JSON格式存储选项
     */
    private String options;
    
    /**
     * JSON格式存储答案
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
     * 是否有附件
     */
    private Boolean hasAttachment;
    
    /**
     * 题库ID
     */
    private Long bankId;
    
    /**
     * 分类ID
     */
    private Long categoryId;
}
