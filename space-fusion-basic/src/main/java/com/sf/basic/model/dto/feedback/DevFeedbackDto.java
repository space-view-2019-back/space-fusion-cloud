package com.sf.basic.model.dto.feedback;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class DevFeedbackDto extends HandleFeedbackDto {

    /**
     * 描述
     */
    @NotEmpty
    private List<Long> handleUsers;

}
