package com.ht.cloud.controller;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.dto.tle.QueryTleDTO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.vo.zte.ZteBatchTleDataVo;
import com.ht.cloud.model.vo.zte.ZtePushConfig;
import com.ht.cloud.model.vo.zte.ZteTlePush;
import com.ht.cloud.model.vo.zte.ZteTleQueryVo;
import com.ht.cloud.service.IBTleService;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.ThreadUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * TLE数据
 */
@Tag(name = "tleController", description = "TLE（两行根数）数据相关的接口，包括查询、导出等功能")
@Slf4j
@RestController
@RequestMapping("/tle")
@SatPermission(apiDesc = "TLE数据", satellite = true)
public class TleController {

    @Autowired
    private IBTleService tleService;

    @Autowired
    private SatBasicFeignService satBasicFeignService;

    /**
     * 查询卫星固定时间段的TLE
     */
    @Operation(summary = "查询TLE数据", description = "查询指定卫星在固定时间段内的TLE数据")
    @SatPermission(apiDesc = "查询卫星固定时间段的TLE", satellite = true)
    @PostMapping("/query")
    public CommonResponse<List<BTle>> query(@RequestBody @Valid QueryTleDTO queryTleDTO) {
        return CommonResponse.success(tleService.lambdaQuery().eq(BTle::getSatelliteId, queryTleDTO.getSatelliteId())
                .between(BTle::getTleTime, queryTleDTO.getStartTime(), queryTleDTO.getEndTime()).orderByDesc(BTle::getTleTime).list());
    }

    /**
     * 根据ZTE条件查询TLE
     */
    @Operation(summary = "根据ZTE条件查询TLE", description = "根据ZTE系统的条件查询TLE数据")
    @SatPermission(apiDesc = "根据ZTE条件查询TLE", satellite = true)
    @PostMapping("/queryByZte")
    public ZteBatchTleDataVo queryByZte(@RequestBody ZteTleQueryVo queryTleDTO) {
        try {
            EntityValidateUtil.valid(queryTleDTO);
        } catch (InvalidParamException e) {
            return ZteBatchTleDataVo.error(e.getMessage());
        }
        queryTleDTO.transToUtc8();
        ZtePushConfig ztePushConfig = JacksonUtil.parseObject(satBasicFeignService.customDictGet(SatCustomDictGlobalConstant.ZTE_PUSH_CONFIG).getInfo(), ZtePushConfig.class);
        if(LocalDateTimeUtil.between(queryTleDTO.getStart(),queryTleDTO.getEnd(), ChronoUnit.HOURS) > ztePushConfig.getTleMaxHour()){
            return ZteBatchTleDataVo.error(String.format("The maximum query interval is：%s hour", ztePushConfig.getTleMaxHour()));
        }

        ZteBatchTleDataVo zteBatchTleDataVo = new ZteBatchTleDataVo();
        tleService.lambdaQuery().eq(BTle::getSatelliteId, ztePushConfig.getSatId())
                .between(BTle::getTleTime, queryTleDTO.getStart(), queryTleDTO.getEnd()).list().forEach(tle -> {
                    zteBatchTleDataVo.addData(tle.getTleTime(), ztePushConfig.getZteSatId(), tle.getTleLine1(), tle.getTleLine2());
                });
        return zteBatchTleDataVo;
    }


    /**
     * TLE测试
     */
    @Operation(summary = "TLE测试", description = "TLE数据测试接口")
    @SatPermission(apiDesc = "TLE测试", satellite = true)
    @PostMapping("/test")
    public CommonResponse<?> test(Long satelliteId) {
        BSatellite satellite = CacheManager.getSatellite(satelliteId);

        tleService.lambdaQuery().eq(BTle::getSatelliteId, satellite.getId())
                .between(BTle::getInsertTime, LocalDateTime.now().minusMonths(1),LocalDateTime.now())
                .orderByAsc(BTle::getInsertTime)
                .list().forEach(tle->{
                    try {
                        new ZteTlePush(tle).start();
                    } catch (Exception e) {
                        log.info("{} TLE解析异常", satellite.getCnName(), e);
                    }
                    ThreadUtil.sleep(3000);
                });
        return CommonResponse.success();
    }

}
