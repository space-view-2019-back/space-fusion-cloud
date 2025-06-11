package com.ht.cloud.model.dto.exam;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;

/**
 * <p>
 * 用户考试DTO
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Data
@NoArgsConstructor
public class ExamUserAnswerDTO {

    /**
     * 用户考试记录id
     */
    @NotNull(message = "用户考试记录id不能为空！")
    private Long id;

    /**
     * 问题类型 1-单选 2-多选 3-判断 4-填空
     */
    @NotNull(message = "问题类型不能为空！")
    private ExamQuestionTypeEnum type;

    /**
     * 答案DTO
     */
    private SaveExamQuestionAnswerDTO answerDTO;

}
