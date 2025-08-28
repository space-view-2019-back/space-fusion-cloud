package com.ht.cloud.model.dto.ins;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateInsUseStatusDTO {
    /**
     * 指令内容
     */
    @NotNull(message = "指令Id不能为空")
    private Long dataId;

    private boolean enable;

}
