package com.ht.cloud.model.dto.exam;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamSyncPaperQuestionContentDTO {

    /**
     * 试卷题目id
     */
    @NotNull(message = "试卷题目id不能为空")
    private Long paperQuestionId;

    /**
     * 试卷id
     */
    @NotNull(message = "试卷id不能为空")
    private Long paperId;

}
