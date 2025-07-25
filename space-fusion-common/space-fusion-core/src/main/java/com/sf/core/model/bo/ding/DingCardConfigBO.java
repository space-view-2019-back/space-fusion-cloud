package com.sf.core.model.bo.ding;

import com.sf.core.model.enums.DingCardTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DingCardConfigBO {

    /**
     * 模板ID
     */
    @NotBlank
    private String templateId;

    /**
     * 请求地址
     */
    @NotBlank
    private String requestUrl;

    /**
     * 是否未打开新地址
     */
    private  boolean openUrl;

}
