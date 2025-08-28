package com.ht.cloud.model.bo.watch;

import com.ht.cloud.model.enums.InstructionQueueStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WatchRuleHandleConfigDTO {


    /**
     * 队列操作
     */
    private InstructionQueueStatusEnum queueOperate;

    /**
     * 是否启动故障
     */
    private boolean autoHandle;

    /**
     * 钉钉预警配置
     */
    private DingHandleConfigDTO dingHandleConfig;


}
