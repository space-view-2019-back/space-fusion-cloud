package com.ht.cloud.service.feign;

import com.ht.cloud.model.bo.FramePlaybackConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * @program: sat-manager-cloud
 * @description: SatTelemetry接口远程调用
 * @author: JiachengLai
 * @create: 2022-04-12
 **/
@FeignClient("sat-telemetry-processing")
public interface SatTelemetryConsumerFeignService {

    /**
     * 回放指定文件路径的遥测数据
     *
     * @param config 遥测回放配置
     */
    @PostMapping("/telemetryFrame/playBackByDat")
    void playBackByDat(@RequestBody FramePlaybackConfig config);

}
