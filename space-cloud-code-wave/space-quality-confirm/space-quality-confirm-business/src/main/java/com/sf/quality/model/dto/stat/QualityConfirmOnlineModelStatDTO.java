package com.sf.quality.model.dto.stat;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QualityConfirmOnlineModelStatDTO {

    /**
     * 型号id
     */
    @NotNull(message = "型号id不能为空")
    private Long modelId;
}
