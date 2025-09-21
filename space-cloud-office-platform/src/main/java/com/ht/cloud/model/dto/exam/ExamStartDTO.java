package com.ht.cloud.model.dto.exam;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.enums.ExamRecordTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * 用户开始考试DTO
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Data
@NoArgsConstructor
public class ExamStartDTO {

    /**
     * id
     */
    @NotNull(message = "id不能为空！")
    private Long id;

    /**
     * 考试类型
     */
    @NotNull(message = "问考试类型不能为空！")
    private ExamRecordTypeEnum type;


}
