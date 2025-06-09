package com.ht.cloud.model.dto.exam;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ExamAnswerMultipleChoiceDTO {
    private List<String> answer;
}
