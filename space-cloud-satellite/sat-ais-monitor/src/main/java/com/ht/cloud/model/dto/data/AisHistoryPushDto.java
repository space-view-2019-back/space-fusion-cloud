package com.ht.cloud.model.dto.data;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data

public class AisHistoryPushDto {

    /**
     * 数据ID
     */
    @NotNull
    private Long dataId;

    /**
     * 重新推送
     * True：  从文件头开始推送
     * False: 从文件推送失败的下标继续推送
     */
    private boolean resetPush;

    private String pushUser;

}
