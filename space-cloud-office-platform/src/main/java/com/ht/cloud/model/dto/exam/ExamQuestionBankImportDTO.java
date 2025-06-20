package com.ht.cloud.model.dto.exam;

import com.baomidou.mybatisplus.annotation.TableField;
import com.ht.cloud.enums.ExamQuestionBankStatusEnum;
import com.ht.cloud.model.entity.BExamQuestionBank;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 题库导入数据传输对象
 */
@Data
public class ExamQuestionBankImportDTO {
    /**
     * 题库名称
     */
    @TableField("题库名称")
    private String name;
    
    /**
     * 发布人
     */
    @TableField("发布人")
    private String publisher;
    
    /**
     * 题目分类
     */
    @TableField("题目分类")
    private String categoryName;
    
    /**
     * 对应试卷数
     */
    @TableField("对应试卷数")
    private Integer questionPaperNum;

    /**
     * 关联课后练习数
     */
    @TableField("关联课后练习数")
    private Integer relationshipExerciseNum;
    
    /**
     * 题目数量
     */
    @TableField("题目数量")
    private Integer questionCount;
    
    /**
     * 状态
     */
    @TableField("状态")
    private String status;
    
    /**
     * 添加时间
     */
    @TableField("添加时间")
    private String createTime;
    
    /**
     * 转换为实体对象
     */
    public BExamQuestionBank transEty(Long categoryId, Long createUserId) {
        BExamQuestionBank bank = new BExamQuestionBank();
        bank.setName(name);
        bank.setCategoryId(categoryId);
        bank.setCreateUserId(createUserId);
        bank.setUpdateUserId(createUserId);
        
        // 处理状态
        if ("使用中".equals(status)) {
            bank.setStatus(ExamQuestionBankStatusEnum.ON);
        } else {
            bank.setStatus(ExamQuestionBankStatusEnum.FORBIDDEN);
        }
        
        // 处理创建时间
        if (createTime != null && !createTime.isEmpty()) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy/M/d H:mm");
                LocalDateTime dateTime = LocalDateTime.parse(createTime, formatter);
                bank.setCreateTime(dateTime);
                bank.setUpdateTime(dateTime);
            } catch (Exception e) {
                // 如果解析失败，使用当前时间
                LocalDateTime now = LocalDateTime.now();
                bank.setCreateTime(now);
                bank.setUpdateTime(now);
            }
        } else {
            LocalDateTime now = LocalDateTime.now();
            bank.setCreateTime(now);
            bank.setUpdateTime(now);
        }
        
        bank.setDeleteFlag(false);
        
        return bank;
    }
} 