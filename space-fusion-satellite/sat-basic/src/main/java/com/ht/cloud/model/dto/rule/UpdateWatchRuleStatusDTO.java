package com.ht.cloud.model.dto.rule;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateWatchRuleStatusDTO {

    @NotNull(message = "版本Id不能为空")
    private Long versionId;

    private boolean enable;

}
