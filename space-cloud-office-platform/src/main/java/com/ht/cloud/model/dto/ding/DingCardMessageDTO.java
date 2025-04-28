package com.ht.cloud.model.dto.ding;

import cn.hutool.core.util.IdUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class DingCardMessageDTO {

    /**
     * 普通参数MAP
     */
    private Map<String, String> cardParamsMap = new HashMap<>();
    /**
     * JSON MAP
     */
    private Map<String, Object> cardJsonParamsMap= new HashMap<>();


}
