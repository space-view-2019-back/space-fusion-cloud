package com.ht.cloud.model.dto.exam;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

/**
 * 考试题目导入数据传输对象
 */
@Data
public class ExamQuestionImportDTO {
    /**
     * 题目类型
     */
    @TableField("题目类型")
    private String type;
    
    /**
     * 题目标题
     */
    @TableField("题目标题")
    private String title;
    
    /**
     * 题目答案
     */
    @TableField("题目答案")
    private String answer;
    
    /**
     * 答案关键字
     */
    @TableField("答案关键字")
    private String answerKeywords;
    
    /**
     * 答案解析
     */
    @TableField("答案解析")
    private String analysis;
    
    /**
     * 评分方式
     */
    @TableField("评分方式")
    private String scoreType;
    
    /**
     * 问答题上传附件
     */
    @TableField("问答题上传附件")
    private String attachment;
    
    /**
     * 选项A
     */
    @TableField("选项A")
    private String optionA;
    
    /**
     * 选项B
     */
    @TableField("选项B")
    private String optionB;
    
    /**
     * 选项C
     */
    @TableField("选项C")
    private String optionC;
    
    /**
     * 选项D
     */
    @TableField("选项D")
    private String optionD;

    /**
     * 选项E
     */
    @TableField("选项E")
    private String optionE;

    /**
     * 选项F
     */
    @TableField("选项F")
    private String optionF;

    /**
     * 选项G
     */
    @TableField("选项G")
    private String optionG;


    /**
     * 选项H
     */
    @TableField("选项H")
    private String optionH;
} 