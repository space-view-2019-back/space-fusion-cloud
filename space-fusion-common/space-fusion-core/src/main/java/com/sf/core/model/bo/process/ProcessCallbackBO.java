package com.sf.core.model.bo.process;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessCallbackBO {

    /**
     * 关联数据ID
     */
    @NotNull
    private Long refId;

    /**
     * 回调数据(不做处理)
     */
    @NotBlank
    private String callbackData;

}
