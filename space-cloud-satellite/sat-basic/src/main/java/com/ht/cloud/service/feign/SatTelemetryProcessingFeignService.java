package com.ht.cloud.service.feign;

import com.ht.cloud.model.bo.FramePlaybackConfig;
import com.ht.cloud.model.bo.watch.QueryWatchParamTotal;
import com.ht.cloud.model.bo.watch.ResetWatchRule;
import com.ht.cloud.model.bo.watch.ShowWatchRuleTotal;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Description:
 *
 * @author wh
 * @date 2021年07月28日
 */
@FeignClient("sat-telemetry-processing")
public interface SatTelemetryProcessingFeignService {

    /**
     * 遥测帧回放(OBS)
     */
    @PostMapping("/telemetryFrame/playBackObsDat")
    CommonResponse<?> playBackObsDat(@RequestBody FramePlaybackConfig config);

    /**
     * 遥测帧回放(绝对地址)
     */
    @PostMapping("/telemetryFrame/playBackByDat")
    CommonResponse<?> playBackByDat(@RequestBody FramePlaybackConfig config);

    /**
     * 遥测数据回放统计
     *
     * @param queryWatchParamTotal
     * @return
     */
    @PostMapping("/watchRule/analyze")
    CommonResponse<ShowWatchRuleTotal> analyze(@RequestBody QueryWatchParamTotal queryWatchParamTotal);

    /**
     * 规则缓存重置
     *
     * @param resetWatchRule
     * @return
     */
    @PostMapping("/watchRule/resetCache")
    CommonResponse<?> resetCache(@RequestBody ResetWatchRule resetWatchRule);
}
