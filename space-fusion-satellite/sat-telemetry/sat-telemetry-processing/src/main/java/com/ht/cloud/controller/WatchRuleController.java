package com.ht.cloud.controller;

import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.util.IdUtil;
import com.ht.cloud.model.bo.FramePlaybackConfig;
import com.ht.cloud.model.bo.watch.QueryWatchParamTotal;
import com.ht.cloud.model.bo.watch.ResetWatchRule;
import com.ht.cloud.model.bo.watch.ShowWatchRuleTotal;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.service.IBPackageService;
import com.ht.cloud.service.IBParamService;
import com.ht.cloud.service.IBWatchRuleService;
import com.ht.cloud.utils.BatchWatchParamAnalyze;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * 判读规则接口
 */
@Slf4j
@RestController
@RequestMapping("watchRule")
@RefreshScope
@SatPermission(apiDesc = "判读规则接口", satellite = true)
public class WatchRuleController {

    @Autowired
    private IBWatchRuleService watchRuleService;

    @Autowired
    private TelemetryFrameController telemetryFrameController;

    @Autowired
    private IBPackageService packageService;

    @Autowired
    private IBParamService paramService;

    /**
     * 重置缓存
     */
    @SatPermission(apiDesc = "重置缓存", satellite = true)
    @PostMapping(value = "/resetCache")
    public CommonResponse<Object> resetCache(@RequestBody ResetWatchRule resetWatchRule) {
        log.info("resetCache 查询条件==》》{}", resetWatchRule);
        watchRuleService.resetCache(resetWatchRule);
        return CommonResponse.success();
    }

    /**
     * 分析判读规则
     */
    @SatPermission(apiDesc = "分析判读规则", satellite = true)
    @PostMapping("/analyze")
    public CommonResponse<ShowWatchRuleTotal> analyze(@RequestBody QueryWatchParamTotal queryWatchParamTotal) {
        try {
            String queryCondition = JacksonUtil.toJsonString(queryWatchParamTotal);
            log.info("查询条件==》》{}", queryCondition);
            TimeInterval timer = DateUtil.timer();
            ShowWatchRuleTotal result = new BatchWatchParamAnalyze(queryWatchParamTotal).batchAnalyze();
            log.info("watchRule 分析完毕，耗时：{}ms", timer.intervalMs());
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("ShowWatchRuleTotal 查询错误 ", e);
            return CommonResponse.error("请求参数错误");
        }
    }


    /**
     * 测试接口
     */
    @SatPermission(apiDesc = "测试接口", satellite = true)
    @PostMapping("/test")
    public CommonResponse<?> test() {
        TelemetryParseConfig parseConfig = TelemetryParseConfig.builder()
                .telemetryPlanId(IdUtil.getSnowflakeNextId())
                .frameInsertTime(Timestamp.valueOf(LocalDateTime.now()))
                .skipDelayedPackage(false)
                .parseParam(true)
                .parseCustomizedParam(false)
                .sendToHealthCheckQueue(true)
                .pushByWebsocket(false)
                .dataTypeEnum(TelemetryParseConfig.DataTypeEnum.PLAYBACK)
                .build();
        FramePlaybackConfig config = FramePlaybackConfig.makeOBSDatConfig(Long.valueOf("8"),
                "qxsjcloud",
                "plan_frame_dat/planFrameData_寰宇_寰宇鸡西7.3米站_滨湖号_2024年01月19日17时03分34秒.dat",
                200, parseConfig);
        telemetryFrameController.playbackObsDat(config);
        return CommonResponse.success(parseConfig.getTelemetryPlanId());

    }
}
