package com.ht.cloud.model.dto.ding;

import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DingPullCardUserDTO {

    /**
     * 钉钉ID
     */
    private String userId;

    public String toJson() {
        return JacksonUtil.toJsonString(this);
    }
}
