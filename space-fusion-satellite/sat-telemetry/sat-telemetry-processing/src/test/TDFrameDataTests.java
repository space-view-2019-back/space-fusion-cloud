package com.ht.cloud;

import com.github.liaochong.myexcel.core.Csv;
import com.github.liaochong.myexcel.core.CsvBuilder;
import com.github.liaochong.myexcel.core.SaxExcelReader;
import com.github.liaochong.myexcel.core.annotation.ExcelColumn;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.service.IBDataTransmissionTaskService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.utils.*;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: TDengine b_frame_data表操作测试类
 * @author: JiachengLai
 * @create: 2023-10-29
 **/
@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class TDFrameDataTests {
    @Autowired
    private IBSatelliteService satelliteService;

    /**
     * 迁移TDengine3.0遥测帧CSV到TDengine3.0中
     */
    @Test
    public void migrateCsvToTDengine() {
        File folder = new File("D:\\遥测帧归类");
        File[] files = folder.listFiles();
        for (File file : files) {
            // 每隔n条进行一次批量操作，然后清理list ，方便内存回收
            final int BATCH_COUNT = 2000;
            // 用于计数正确的遥测帧数据条数
            final AtomicLong counter = new AtomicLong(0);

            // 对CSV文件数据进行读取并排序
            CsvDataProcessor csvDataProcessor = new CsvDataProcessor(file);
            TreeSet<BFrameData> sortedFrameDataSet = csvDataProcessor.getSortedFrameDataSet();

            /* 将数据分批次推送到MQ进行入库 */
            List<BFrameData> dataList = new ArrayList<>(BATCH_COUNT);
            for (BFrameData data : sortedFrameDataSet) {
                dataList.add(data);
                if (dataList.size() >= BATCH_COUNT) {
                    pushBatchToRocketMQ(counter, dataList);
                    dataList.clear();
                }
            }
            if (!dataList.isEmpty()) {
                pushBatchToRocketMQ(counter, dataList);
                dataList.clear();
            }
            String msg = MessageFormat.format("{0}所有数据解析完成！正确条数{1}，常规错误条数{2}，微厘错误条数{3}，星时错误条数{4}",
                    file.getAbsoluteFile(),
                    counter.get(),
                    csvDataProcessor.getRegularErrCounter().get(),
                    csvDataProcessor.getAlnesErrCounter().get(),
                    csvDataProcessor.getSatelliteTimeErrorCounter().get());
            log.info(msg);
            FileUtil.appendString(msg + System.lineSeparator(), FileUtil.newFile("D:\\遥测帧回放.txt"), StandardCharsets.UTF_8);
            // 等待数据完全推送到RocketMQ
            ThreadUtil.safeSleep(30000);
        }
    }

    /**
     * 批量推送遥测帧数据到MQ进行数据入库
     *
     * @param dataList 待推送的数据列表
     */
    private void pushBatchToRocketMQ(AtomicLong counter, List<BFrameData> dataList) {
        // TODO ：适配RocketMQ5.0
        // long mqMsgNum = SpringUtil.getBean(IConsumerService.class).queryGroupMessageNum(RocketMQGlobalConstant.CONSUMER_TDENGINE_FRAME_DATA_SAVE_MSG_GROUP);
        // if (mqMsgNum > 30000) {
        //     ThreadUtil.safeSleep(2000);
        // }
        // SpringUtil.getBean(IRocketMQService.class).syncBatchSendOrderly(
        //         RocketMQGlobalConstant.TOPIC_TDENGINE_FRAME_DATA_SAVE_MSG,
        //         dataList.stream()
        //                 .map(e -> MessageBuilder.withPayload(JacksonUtil.toJsonString(e)).build())
        //                 .toList()
        // );
        // log.info("批量推送{}条数据到RocketMQ，累计推送条数{}", dataList.size(), counter.addAndGet(dataList.size()));
    }

    @Data
    public static class CsvDataProcessor {
        /**
         * 存储按卫星时间排序的遥测帧数据集合
         */
        private final TreeSet<BFrameData> sortedFrameDataSet = new TreeSet<>(
                Comparator.comparing(BFrameData::getSatelliteId)
                        .thenComparing(BFrameData::getType)
                        .thenComparing(BFrameData::getSatelliteTime));

        /**
         * 存储数传任务的ID集合
         */
        private final Set<Long> dataTransmissionTaskIds;

        /**
         * 用于计数常规错误的遥测帧数据条数
         */
        private final AtomicLong regularErrCounter = new AtomicLong(0);

        /**
         * 用于计数微厘错误的遥测帧数据条数
         */
        private final AtomicLong alnesErrCounter = new AtomicLong(0);

        /**
         * 遥测帧星时错误计数器
         */
        private final AtomicLong satelliteTimeErrorCounter = new AtomicLong(0);

        private final static long ERROR_SATELLITE_TIME_THRESHOLD = 90L * 24 * 60 * 60 * 1000; // 90天的毫秒数

        public CsvDataProcessor(File file) {
            // 获取数传圈次id
            dataTransmissionTaskIds = SpringUtil
                    .getBean(IBDataTransmissionTaskService.class)
                    .list()
                    .stream()
                    .map(BDataTransmissionTask::getId)
                    .collect(Collectors.toSet());
            // 对数据进行排序
            this.readAndSort(file);
        }

        public void readAndSort(File file) {
            /* 从CSV中读取数据并进行排序 */
            SaxExcelReader.of(BFrameDataCsvBO.class)
                    .sheet(0)
                    .ignoreBlankRow()
                    .stopReadingOnBlankRow()
                    .readThen(file, rowData -> {
                        BFrameData frameData = convert(rowData);
                        if (frameData != null) {
                            sortedFrameDataSet.add(frameData);
                        }
                    });
        }

        /**
         * 转换行数据为 BFrameData 对象
         *
         * @param frameDataCsvBO 行数据
         * @return BFrameData 对象，如果转换失败返回 null
         */
        private BFrameData convert(BFrameDataCsvBO frameDataCsvBO) {
            long satelliteId = frameDataCsvBO.getSatelliteId();
            BSatellite satellite = CacheManager.getBSatellite(satelliteId);
            if (satellite == null || satellite.getFrameType() == null) {
                return null;
            }
            BFrameData frameData = new BFrameData();
            frameData.setSatelliteTime(DateUtil.toTimestamp(frameDataCsvBO.getSatelliteTime(), "yyyy-MM-dd HH:mm:ss.SSS"));
            frameData.setBase64Data(frameDataCsvBO.getBase64Data().getBytes(StandardCharsets.UTF_8));
            String csvBOSeq = frameDataCsvBO.getSeq();
            frameData.setSeq(csvBOSeq == null || csvBOSeq.equals("NULL") ? null : Integer.parseInt(csvBOSeq));
            frameData.setValid(frameDataCsvBO.getValid() == 1);
            frameData.setInsertTime(DateUtil.toTimestamp(frameDataCsvBO.getInsertTime(), "yyyy-MM-dd HH:mm:ss.SSS"));
            long taskId = frameDataCsvBO.getTaskId();
            frameData.setTaskId(taskId);
            frameData.setSatelliteId(satelliteId);
            frameData.setTypeEnum(dataTransmissionTaskIds.contains(taskId) ? TelemetryTypeEnum.CAN_MIXED : TelemetryTypeEnum.MIXED);

            /* 修正遥测帧数据 */
            fixFrameData(satellite, frameData);

            /* 去除星时错误数据 */
            if ((frameData.getInsertTime().getTime() - frameData.getSatelliteTime().getTime()) > ERROR_SATELLITE_TIME_THRESHOLD) {
                String msg = MessageFormat.format("[{0}]星，遥测帧疑似星时错误，satelliteTime[{1}],insertTime[{2}]",
                        satelliteId, DateUtil.formatAccurately(frameData.getSatelliteTime()), DateUtil.formatAccurately(frameData.getInsertTime()));
                FileUtil.appendString(msg + System.lineSeparator(), FileUtil.newFile("D:\\遥测帧回放星时错误.txt"), StandardCharsets.UTF_8);
                satelliteTimeErrorCounter.incrementAndGet();
                return null;
            }
            frameData.setBase64Data(null);
            return frameData;
        }

        /**
         * 修正遥测帧数据
         *
         * @param satellite 卫星信息
         * @param frameData 遥测帧数据
         */
        private void fixFrameData(BSatellite satellite, BFrameData frameData) {
            byte[] data = frameData.getData();

            switch (satellite.getFrameType()) {
                case REGULAR -> {
                    if (data.length == 512) {
                        // 数据正确，无需处理
                        return;
                    }
                    // 数据错误，进行处理
                    String dataHex = ByteUtil.toHex(data);
                    regularErrCounter.incrementAndGet();
                    Matcher matcher = RegexUtil.getMatcher(satellite.getRegularFrameParseConfig().getFrameRegex(), dataHex);
                    if (matcher.find()) {
                        frameData.setData(HexUtil.hexToBytes(matcher.group()));
                    }
                }
                case ALNES -> {
                    /* 数据提取 */
                    String dataHex = ByteUtil.toHex(data);
                    String pkgCode = dataHex.substring(0, 4);
                    String pkgLen = dataHex.substring(4, 8);
                    BPackage pkg = CacheManager.getBPackage(satellite.getId(), pkgCode);
                    if (pkg == null) {
                        alnesErrCounter.incrementAndGet();
                        return;
                    }
                    int len = HexUtil.hexToInt(pkgLen); // 信息类型+信息长度+信息时间=80b
                    Integer rightPkgLen = pkg.getPkgLen();
                    if (len != rightPkgLen) {
                        alnesErrCounter.incrementAndGet();
                        return;
                    }
                    dataHex = dataHex.substring(0, len << 1);
                    frameData.setData(HexUtil.hexToBytes(dataHex));
                }
            }
        }
    }

    /**
     * 迁移TDengine3.0遥测帧CSV按星归类
     */
    @Test
    public void classifyCSV() {
        // 按星进行遥测帧数据排序后入库
        File file = new File("D:\\BFrameData_1028new.csv");

        List<BSatellite> satellites = SpringUtil.getBean(IBSatelliteService.class)
                .lambdaQuery()
                .isNotNull(BSatellite::getFrameType)
                .orderByAsc(BSatellite::getId)
                .list();

        Map<Long, AtomicLong> satIdCounterMap = new HashMap<>();
        Map<Long, File> satIdFileMap = new HashMap<>();
        Map<Long, List<BFrameDataCsvBO>> satIdDataMap = new HashMap<>();

        for (BSatellite satellite : satellites) {
            Long satelliteId = satellite.getId();
            satIdCounterMap.put(satelliteId, new AtomicLong(0));
            satIdFileMap.put(satelliteId, new File("D:\\遥测帧归类\\" + satelliteId + ".csv"));
        }

        SaxExcelReader.of(BFrameDataCsvBO.class)
                .sheet(0)
                .rowFilter(row -> row.getRowNum() > 0)
                .ignoreBlankRow()
                .stopReadingOnBlankRow()
                .readThen(file, rowData -> {
                    Long satelliteId = rowData.getSatelliteId();
                    List<BFrameDataCsvBO> dataList = satIdDataMap.computeIfAbsent(satelliteId, k -> new ArrayList<>());
                    dataList.add(rowData);

                    // 检查是否积攒了10万条数据，如果是则进行批量追加
                    if (dataList.size() >= 100000) {
                        appendData(satelliteId, dataList, satIdFileMap, satIdCounterMap);
                        dataList.clear();
                    }
                });

        // 处理剩下的数据
        for (Map.Entry<Long, List<BFrameDataCsvBO>> entry : satIdDataMap.entrySet()) {
            Long satelliteId = entry.getKey();
            List<BFrameDataCsvBO> dataList = entry.getValue();
            if (!dataList.isEmpty()) {
                appendData(satelliteId, dataList, satIdFileMap, satIdCounterMap);
            }
        }

        log.info("归类完成！数据归类情况{}", JacksonUtil.toJsonString(satIdCounterMap));
    }

    /**
     * 追加数据到CSV文件
     *
     * @param satelliteId     卫星ID
     * @param dataList        数据列表
     * @param satIdFileMap    星id到文件的映射
     * @param satIdCounterMap 星id到计数器的映射
     */
    private void appendData(Long satelliteId, List<BFrameDataCsvBO> dataList,
                            Map<Long, File> satIdFileMap, Map<Long, AtomicLong> satIdCounterMap) {
        try (CsvBuilder<BFrameDataCsvBO> csvBuilder = CsvBuilder.of(BFrameDataCsvBO.class).noTitles()) {
            csvBuilder.append(dataList);
            Csv csv = csvBuilder.build();
            csv.write(satIdFileMap.get(satelliteId).toPath(), true);
            satIdCounterMap.get(satelliteId).addAndGet(dataList.size());
        } catch (IOException e) {
           throw new InvalidParamException(e);
        }
    }

    @Data
    public static class BFrameDataCsvBO {
        /**
         * 星上时间，TS
         * 这里不用Timestamp类型，因为MyExcel在将Timestamp写入csv时有问题
         */
        @ExcelColumn(index = 0)
        private String satelliteTime;

        /**
         * data进行Base64Encode之后的数据
         * TDengine中data字段其实存储的是这个
         */
        @ExcelColumn(index = 1)
        private String base64Data;

        /**
         * 原帧数据
         */
        @ExcelColumn(index = 2)
        private String seq;

        /**
         * 是否有效帧(false-无效 true-有效)
         */
        @ExcelColumn(index = 3)
        private Integer valid;

        /**
         * 入库时间
         * 这里不用Timestamp类型，因为MyExcel在将Timestamp写入csv时有问题
         */
        @ExcelColumn(index = 4)
        private String insertTime;

        /**
         * 测控/数传任务id
         * 对应b_telemetry_plan/b_data_transmission_task表id
         */
        @ExcelColumn(index = 5)
        private Long taskId;

        /**
         * b_satellite表id，TAG
         */
        @ExcelColumn(index = 6)
        private Long satelliteId;

        /**
         * 遥测数据类型，TAG
         * 对应TelemetryTypeEnum枚举类
         * MybatisPlus v3.5.3.2中的通用枚举与TDengine驱动暂不兼容无法自动转换
         * TODO：等TDengine修复此问题后将类型改回 TelemetryTypeEnum type
         */
        @ExcelColumn(index = 7)
        private Byte type;
    }
}
