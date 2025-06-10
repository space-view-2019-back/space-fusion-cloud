package com.ht.cloud.model.dto.exam;

import com.ht.cloud.enums.ExamQuestionBankStatusEnum;
import com.ht.cloud.enums.ExamTaskStatusEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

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
public class SaveExamTaskSwitchStatusDTO {

    /**
     * 主键id
     */
    @NotNull(message = "id不能为空")
    private Long id;

    /**
     * 状态
     */
    @NotNull(message = "状态不能为空")
    private ExamTaskStatusEnum status;


}
