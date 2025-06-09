package com.ht.cloud.model.dto.exam;

import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.model.entity.BExamQuestion;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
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
public class SaveExamQuestionOptionDTO {

    private String key;

    private String value;

}
