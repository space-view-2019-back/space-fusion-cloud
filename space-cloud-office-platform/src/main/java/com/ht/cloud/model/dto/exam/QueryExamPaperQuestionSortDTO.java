package com.ht.cloud.model.dto.exam;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryExamPaperQuestionSortDTO {

    /**
     * 试卷id
     */
    private Long paperId;


}
