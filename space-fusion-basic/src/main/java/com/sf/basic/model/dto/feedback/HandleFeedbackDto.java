package com.sf.basic.model.dto.feedback;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class HandleFeedbackDto {

    /**
     * 标题
     */
    @NotNull
    private Long dataId;

    /**
     * 描述
     */
    private String description;

}
