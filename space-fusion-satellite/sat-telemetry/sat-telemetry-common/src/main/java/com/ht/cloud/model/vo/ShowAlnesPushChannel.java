package com.ht.cloud.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShowAlnesPushChannel {

    /**
     * 是否可以更新
     */
    private boolean update;

    /**
     *   微厘数推送渠道 (01:S频道, 06:X频道，如果为空，推送全部)
     */
    private String pushChannel;

}
