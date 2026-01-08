package com.ht.cloud.model.bo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommandInfo {

    /**
     * JSON 字符串
     */
    private String jsonData;

    /**
     * 渠道
     */
    private String channel;

}
