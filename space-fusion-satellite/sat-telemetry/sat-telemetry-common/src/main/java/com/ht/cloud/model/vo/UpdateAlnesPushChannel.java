package com.ht.cloud.model.vo;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class UpdateAlnesPushChannel {

    /**
     * 卫星ID
     */
    @NotEmpty
    private List<Long> satelliteIds;

    /**
     *   微厘数推送渠道 (01:S频道, 06:X频道，如果为空，推送全部)
     */
    private String pushChannel;

}
