package com.ht.cloud;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.constant.RocketMQGlobalConstant;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IConsumerService;
import com.ht.cloud.service.ITDBFrameDataService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2023-10-29
 **/
@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class TDPackageDataTests {
    @Autowired
    private IRocketMQService rocketMQService;

    @Autowired
    private ITDBFrameDataService tdFrameDataService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IConsumerService IConsumerService;

    @Test
    public void testSatellite() {
        BSatellite satellite = satelliteService.getById(14L);
        LocalDateTime satelliteTime = LocalDateTime.now(), insertTime = satelliteTime.plusMinutes(1);
        log.info("satelliteTime {} insertTime {}", satelliteTime, insertTime);
        DelayFlagEnum delayFlag = satellite.getDelayOffsetRange() < 0L ? DelayFlagEnum.REALTIME :
                (DelayFlagEnum.getEnum(LocalDateTimeUtil.between(satelliteTime, insertTime, ChronoUnit.SECONDS) > satellite.getDelayOffsetRange()));
        log.info("delayFlag {}", delayFlag);
    }

    @Test
    public void testMq() {
        List<BSatellite> satelliteList = satelliteService.lambdaQuery().eq(BSatellite::getStatus, true).list();
        AtomicInteger integer = new AtomicInteger(1);
        while (integer.get() > 0) {
            SelectVO selectVO = new SelectVO();
            selectVO.setLabel(String.valueOf(System.currentTimeMillis() / 1000));
            satelliteList.forEach(satellite -> {
                rocketMQService.syncSendOrderly(RocketMQGlobalConstant.TOPIC_TELEMETRY_FRAME_DATA_MSG.concat(satellite.getId().toString()), selectVO);
            });
            integer.incrementAndGet();
            ThreadUtil.safeSleep(1000);
        }
    }

    /**
     * 查询TDengine3.0数据库中遥测帧数据并自动进行遥测包解析入库
     */
    @Test
    public void parseAllFrameToPackage() {
        // final int pushThreshold = 2000;
        // List<BSatellite> satellites = this.satelliteService.lambdaQuery()
        //         .isNotNull(BSatellite::getFrameType)
        //         .orderByAsc(BSatellite::getId)
        //         .list();
        //
        // Set<BPackageData> bulkPushData = new TreeSet<>(
        //         Comparator.comparing(BPackageData::getPackageId)
        //                 .thenComparing(BPackageData::getType)
        //                 .thenComparing(BPackageData::getSatelliteTime));
        // for (BSatellite satellite : satellites) {
        //     Set<String> dataSet = new HashSet<>();
        //     AtomicInteger pushCount = new AtomicInteger(0);
        //     // LocalDateTime startTime = DateUtil.toLocalDateTime("2019-01-01 00:00:00");
        //     LocalDateTime startTime = DateUtil.toLocalDateTime("2023-10-28 00:00:00");
        //     LocalDateTime endTime = DateUtil.toLocalDateTime("2024-01-01 00:00:00");
        //     List<LocalDateTime[]> splitTimes = DateUtil.splitByMonth(startTime, endTime, 1);
        //     for (LocalDateTime[] timeRanges : splitTimes) {
        //         Long satelliteId = satellite.getId();
        //         log.info("开始解析{}-->{}/{}", satelliteId, timeRanges[0], timeRanges[1]);
        //         List<BFrameData> frameDataList = tdFrameDataService.query(
        //                 satelliteId,
        //                 null,
        //                 TimeTypeEnum.SATELLITE_TIME,
        //                 true,
        //                 timeRanges[0],
        //                 timeRanges[1]);
        //
        //         Iterator<BFrameData> iterator = frameDataList.iterator();
        //         while (iterator.hasNext()) {
        //             BFrameData frameData = iterator.next();
        //             try {
        //                 FrameUnpackResult frameUnpackResult = TelemetryFrameFactory.makeTelemetryFrame(
        //                         new TelemetryFrameDataMessage(satelliteId, frameData.getData(),
        //                                 new TelemetryParseConfig(frameData.getTaskId(),
        //                                         frameData.getInsertTime(),
        //                                         TelemetryParseConfig.DataTypeEnum.ONLY_UNPACK_PACKAGE,
        //                                         frameData.getType() == 6))).unpack();
        //                 List<BPackageData> packageDataList = frameUnpackResult.getPackageDataList();
        //                 bulkPushData.addAll(packageDataList);
        //
        //                 packageDataList.forEach(e -> dataSet.add(DateUtil.formatAccurately(e.getSatelliteTime()) + "_" + e.getPackageId() + "_" + e.getType()));
        //
        //                 if (bulkPushData.size() > pushThreshold) {
        //                     // TODO ：适配RocketMQ5.0
        //                     long mqMsgNum = IConsumerService.queryGroupMessageNum(RocketMQGlobalConstant.CONSUMER_TDENGINE_PACKAGE_DATA_SAVE_MSG_GROUP);
        //                     if (mqMsgNum > 30000) {
        //                         ThreadUtil.safeSleep(2000);
        //                     }
        //
        //                     rocketMQService.syncBatchSendOrderly(
        //                             RocketMQGlobalConstant.TOPIC_TDENGINE_PACKAGE_DATA_SAVE_MSG,
        //                             bulkPushData.stream()
        //                                     .map(e -> {
        //                                         pushCount.incrementAndGet();
        //                                         e.setBPackage(null);
        //                                         return MessageBuilder.withPayload(JacksonUtil.toJsonString(e)).build();
        //                                     })
        //                                     .toList()
        //                     );
        //                     bulkPushData.clear();  // 清空缓存列表
        //                 }
        //             } catch (Exception e) {
        //                 e.printStackTrace();
        //             }
        //             iterator.remove();
        //         }
        //
        //         // 如果最后还有剩余数据，进行最后一次推送
        //         if (!bulkPushData.isEmpty()) {
        //             rocketMQService.syncBatchSendOrderly(
        //                     RocketMQGlobalConstant.TOPIC_TDENGINE_PACKAGE_DATA_SAVE_MSG,
        //                     bulkPushData.stream()
        //                             .map(e -> {
        //                                 pushCount.incrementAndGet();
        //                                 e.setBPackage(null);
        //                                 return MessageBuilder.withPayload(JacksonUtil.toJsonString(e)).build();
        //                             })
        //                             .toList()
        //             );
        //             bulkPushData.clear();
        //         }
        //     }
        //     FileUtil.appendString(MessageFormat.format("卫星-->{0}已完成!解析数量{1}，推送数量{2}...", +satellite.getId(), dataSet.size(), pushCount.get()) + System.lineSeparator()
        //             , cn.hutool.core.io.FileUtil.newFile("D:\\新建文本文档.txt"), StandardCharsets.UTF_8);
        //     System.out.println();
        // }
    }
}
