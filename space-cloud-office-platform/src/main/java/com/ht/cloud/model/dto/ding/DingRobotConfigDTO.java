package com.ht.cloud.model.dto.ding;

import com.ht.cloud.utils.DingTalkUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class DingRobotConfigDTO {

    /**
     * 机器人webhook
     */
    private String webhook;

    /**
     * 机器人自签key
     */
    private String signKey;

}
