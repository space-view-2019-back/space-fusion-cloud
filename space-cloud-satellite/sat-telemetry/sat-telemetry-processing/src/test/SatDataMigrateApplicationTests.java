package com.ht.cloud;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.service.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-03-15
 **/
@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SatDataMigrateApplicationTests {

    @Autowired
    private IBParamService paramService;

    @Autowired
    private IBCurveService curveService;

    @Autowired
    private IBCurvePointService curvePointService;

    @Autowired
    private IBPackageService packageService;

    @Autowired
    private IBInstructionService instructionService;

    @Autowired
    private ITDBFrameDataService tdFrameDataService;

    @Autowired
    private ITDBPackageDataService tdPackageDataService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBFrameDataService frameDataService;

    @Test
    public void resetTDTable() {
        List<Long> satelliteIds = StrUtil.split("1719910148746375169,1719910148746375171,1719910148746375170,1719910148746375168", ",").stream().map(Long::valueOf).collect(Collectors.toList());
        dropTDPackageTable(satelliteIds);
        dropTDFrameTable(satelliteIds);
    }

    public void dropTDPackageTable(List<Long> satelliteIds) {
        packageService.lambdaQuery()
                .in(BPackage::getSatelliteId, satelliteIds)
                .list()
                .stream()
                .parallel()
                .forEach(pkg -> tdPackageDataService.dropTables(pkg.getId()));
    }

    @Test
    public void countPackageBySatellite() {
        this.satelliteService
                .lambdaQuery()
                .notIn(BSatellite::getId, 1L, 2L, 3L, 4L, 5L, 6L, 7L, 9L, 12L, 13L, 14L, 15L, 1669533265940807681L, 1669533294965391361L, 1669533018032275457L)
                .orderByAsc(BSatellite::getId)
                .list()
                .forEach(satellite -> {
                    Long satelliteId = satellite.getId();
                    long count = tdPackageDataService.count(satelliteId);
                    log.info("卫星{}遥测包数量为{}", satelliteId, count);
                });
    }

    public void dropTDFrameTable(List<Long> satelliteIds) {
        satelliteIds.forEach(satelliteId -> {
            tdFrameDataService.dropTables(satelliteId);
        });
    }

    private void clearSatelliteData(Long satelliteId) {
        log.info("清空 {}数据", satelliteId);
        packageService.lambdaUpdate().eq(BPackage::getSatelliteId, satelliteId).remove();
        paramService.lambdaUpdate().eq(BParam::getSatelliteId, satelliteId).remove();
        curveService.lambdaUpdate().eq(BCurve::getSatelliteId, satelliteId).remove();
        curvePointService.lambdaUpdate().eq(BCurvePoint::getSatelliteId, satelliteId).remove();
        instructionService.lambdaUpdate().eq(BInstruction::getSatelliteId, satelliteId).remove();
    }

    @Test
    public void pushFrameData() {
        List<BSatellite> satelliteList = satelliteService.lambdaQuery().in(BSatellite::getId, Arrays.asList(9L, 12L, 13L)).list();
        Map<Long, BSatellite> satelliteMap = satelliteList.stream().collect(Collectors.toMap(BSatellite::getId, e -> e));
//        Map<Long,BFixLog> fixLogMap = fixLogService.lambdaQuery().eq(BFixLog::getType,2).list().stream().collect(Collectors.toMap(item->item.getSatelliteId(),e->e));
        satelliteMap.forEach((satId, satellite) -> {
            AtomicLong emptyCount = new AtomicLong(0);
            boolean isStart = true;
            while (isStart) {
                List<BFrameData> frameDataList = frameDataService.lambdaQuery()
                        .eq(BFrameData::getSatelliteId, satId)
                        .list();
                if (CollectionUtil.isNotEmpty(frameDataList)) {
                    frameDataList.forEach(frameData -> {
                        emptyCount.incrementAndGet();
                        /*异步推送至MQ进行遥测数据解析,默认三秒超时*/
//                        TelemetryFrameDataMessage tcpData = new TelemetryFrameDataMessage(frameData.getSatelliteId(), frameData.getFrameData(),
//                                new TelemetryParseConfig(frameData.getTaskId(), frameData.getInsertTime()));
//                        tcpData.getParseConfig().setPushByWebsocket(false);
//                        rocketMQService.syncSendOrderly(RocketMQGlobalConstant.TOPIC_TCP_DATA_MSG, tcpData);
//                        ThreadUtil.safeSleep(20);
//                        log.info("开始导入 {} 数据,共{}条",satellite.getCnName(),emptyCount.get());
//                        fixLog.setFileName(String.valueOf(frameData.getId()));
                    });
//                    fixLogService.saveOrUpdate(fixLog);
                    isStart = false;
                } else {
                    isStart = false;
                }
            }
            log.info("完成导入 {} 数据,共{}条", satellite.getCnName(), emptyCount.get());
        });
    }
}
