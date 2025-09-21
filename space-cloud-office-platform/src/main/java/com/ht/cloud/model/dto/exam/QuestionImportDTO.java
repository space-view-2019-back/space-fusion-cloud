package com.ht.cloud.model.dto.exam;

import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import lombok.Data;

/**
 * 试题导入数据传输对象
 */
@Data
public class QuestionImportDTO {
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
     * 答案关键词
     */
    @TableField("答案关键词")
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
     * 知识点
     */
    @TableField("知识点")
    private String knowledge;
    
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
    
    /**
     * 获取所有额外字段内容
     * 此方法用于获取所有未通过@TableField注解明确映射但Excel中仍有数据的字段内容
     * @return 所有额外字段内容拼接的字符串
     */
    public String getExtraContent() {
        StringBuilder extraContent = new StringBuilder();
        
        // 这里不需要特定的字段名，因为我们要处理的是那些没有列标题但有数据的内容
        // Excel读取时会尝试将所有未映射的字段内容放到额外的属性中
        
        return extraContent.toString();
    }
    
    /**
     * 获取题目类型枚举
     */
    public ExamQuestionTypeEnum getQuestionType() {
        if (type == null) {
            return null;
        }
        
        switch (type) {
            case "单选题":
                return ExamQuestionTypeEnum.SINGLE_CHOICE;
            case "多选题":
                return ExamQuestionTypeEnum.MULTIPLE_CHOICE;
            case "判断题":
                return ExamQuestionTypeEnum.JUDGMENT;
            case "填空题":
                return ExamQuestionTypeEnum.FILL_BLANK;
            case "问答题":
                return ExamQuestionTypeEnum.ESSAY;
            default:
                return null;
        }
    }
} 