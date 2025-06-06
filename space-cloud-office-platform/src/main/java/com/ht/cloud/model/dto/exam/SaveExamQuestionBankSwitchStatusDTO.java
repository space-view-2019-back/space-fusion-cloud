package com.ht.cloud.model.dto.exam;

import com.ht.cloud.enums.ExamQuestionBankDifficultyLevelEnum;
import com.ht.cloud.enums.ExamQuestionBankStatusEnum;
import com.ht.cloud.model.entity.BExamQuestionBank;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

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
public class SaveExamQuestionBankSwitchStatusDTO {

    /**
     * 主键id
     */
    @NotNull(message = "id不能为空")
    private Long id;

    /**
     * 状态 0禁用 1启用
     */
    @NotNull(message = "状态不能为空")
    private ExamQuestionBankStatusEnum status;


}
