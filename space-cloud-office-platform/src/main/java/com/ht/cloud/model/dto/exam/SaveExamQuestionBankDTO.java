package com.ht.cloud.model.dto.exam;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.enums.ExamQuestionBankDifficultyLevelEnum;
import com.ht.cloud.enums.ExamQuestionBankStatusEnum;
import com.ht.cloud.model.entity.BExamQuestionBank;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 添加考试题库
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Data
@NoArgsConstructor
public class SaveExamQuestionBankDTO {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 题库名称
     */
    @NotBlank(message = "题库名称不能为空")
    private String name;

    /**
     * 题库分类id
     */
    @NotNull(message = "题库分类id不能为空")
    private Long categoryId;

    /**
     * 难易程度
     */
    @NotNull(message = "难易程度不能为空")
    private ExamQuestionBankDifficultyLevelEnum difficultyLevel;


    public BExamQuestionBank transEty() {
        BExamQuestionBank bExamQuestionBank = new BExamQuestionBank();
        bExamQuestionBank.setName(name);
        bExamQuestionBank.setCategoryId(categoryId);
        bExamQuestionBank.setDifficultyLevel(difficultyLevel);
        bExamQuestionBank.setStatus(ExamQuestionBankStatusEnum.ON);
        bExamQuestionBank.setDeleteFlag(false);
        bExamQuestionBank.setCreateTime(LocalDateTime.now());
        bExamQuestionBank.setUpdateTime(LocalDateTime.now());
        bExamQuestionBank.setCreateUserId(SpaceFusionStpUtil.getLoginId());
        bExamQuestionBank.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        return bExamQuestionBank;
    }

    public BExamQuestionBank transUpdateEty() {
        BExamQuestionBank bExamQuestionBank = new BExamQuestionBank();
        bExamQuestionBank.setId(id);
        bExamQuestionBank.setName(name);
        bExamQuestionBank.setCategoryId(categoryId);
        bExamQuestionBank.setDifficultyLevel(difficultyLevel);
        bExamQuestionBank.setUpdateTime(LocalDateTime.now());
        bExamQuestionBank.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        return bExamQuestionBank;
    }
}
