package com.ht.cloud;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.controller.DataTransmissionController;
import com.ht.cloud.dataHandler.DataTransmissionHandler;
import com.ht.cloud.model.bo.datatransmission.DataTransmissionFrameField;
import com.ht.cloud.model.bo.datatransmission.DataTransmissionParseConfig;
import com.ht.cloud.model.entity.BDataTransmissionFrameConfig;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.DataTransmissionFieldTypeEnum;
import com.ht.cloud.service.IBDataTransmissionFrameConfigService;
import com.ht.cloud.service.IBDataTransmissionTaskService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.utils.*;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.io.File;
import java.io.FileOutputStream;
import java.util.*;
import java.util.regex.Matcher;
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
public class SatDataTransmissionApplicationTests {
    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;

    @Autowired
    private IBDataTransmissionFrameConfigService dataTransmissionFrameConfigService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private DataTransmissionController dataTransmissionController;

    @Test
    public void extractAisData() throws Exception {
        String outputFilePath = "E:\\Download\\output.dec";

        byte[] fileBytes = FileUtil.readBytes("E:\\Download\\HN0102_20220302225159_ZW_04.dec");
        String fileHex = ByteUtil.toHex(fileBytes);

        /* 原始帧提取 */
        List<String> aisFrameList = new ArrayList<>();
        Matcher matcher = RegexUtil.getMatcher("B87E(.*?)7E7EB87E", fileHex);
        while (matcher.find()) {
            aisFrameList.add(matcher.group());
        }

        /* 原始帧处理 */
        List<String> processedFrameList = new ArrayList<>();
        aisFrameList.forEach(aisFrame -> {
            Matcher frameMatcher = RegexUtil.getMatcher("B87E(.{2})(.{12})(.*?)7E7EB87E", aisFrame);
            if (frameMatcher.find()) {
                String channelCode = frameMatcher.group(1);
                String satelliteTime = frameMatcher.group(2);
                String data = frameMatcher.group(3);

                /* 数据域按字节高低位反转 */
                String[] splits = StrUtil.split(data, 2);
                String processedData = "";
                for (String split : splits) {
                    String splitBin = HexUtil.hex2Bin(split);
                    processedData += HexUtil.binToHex(StrUtil.reverse(splitBin));
                }

                String processedFrame = "B87E" + channelCode + processedData + "7E7EB87E";
                processedFrameList.add(processedFrame);
            }
        });

        FileOutputStream outputStream = new FileOutputStream(outputFilePath, true);
        for (String processedFrame : processedFrameList) {
            if (processedFrame.length() % 2 == 0) {
                if (RegexUtil.getMatcher("B87E(.*?)7E7E", processedFrame).find()) {
                    outputStream.write(HexUtil.hexToBytes(processedFrame.substring(0, processedFrame.length() - 4)));
                }
            }
        }
        outputStream.close();
    }

    @Test
    public void test() {
        String source = "E:\\陀螺485_CA_80.0Mbps_1200.00MHz_202311050949571721331964549578754_28.dec";
        String output = "E:\\output\\";
        dataTransmissionController.handleDataTransmissionFile(1719910407820042261L, 1467747670138425344L, source, output);
    }

    @Test
    public void testExtractHN2AncillaryData() {
        String canFilePath = "E:\\Download\\CAN数据.dat";
        List<String> ancillaryDataList = DataTransmissionHandler.extractHN2AncillaryData(new File(canFilePath));
        /* 解析辅助数据 */
        ancillaryDataList.forEach(ancillaryData -> {
            Map<String, Object> paramMap = new HashMap<>();
            paramMap.put("satelliteId", 13L);
            paramMap.put("packageName", "星敏广播包");
            paramMap.put("packageData", ancillaryData);
            paramMap.put("planId", 1L);
            HttpUtil.requestByGateway(HttpUtil.RequestType.POST_FORM,
                    String.format("%s/sat-telemetry/paramData/handleCustomizedPackage", "http://127.0.0.1:7000"),
                    JacksonUtil.toJsonString(paramMap),
                    null);
        });
    }

    @Test
    public void handlerDirectory() {

        Map<String, Long> satIdMap = new HashMap<>();

        satIdMap.put("TM0401", 1719909060907421696L);
        satIdMap.put("TM0402", 1719909060907421697L);
        satIdMap.put("TM0403", 1719909060907421698L);
        satIdMap.put("TM0404", 1719909060907421699L);

        String path = "E:\\test_data\\frame\\地面站\\04组出厂前数传数据";
        Arrays.stream(com.ht.cloud.utils.FileUtil.ls(path)).forEach(file -> {
            if (file.isFile()) {
                Long satelliteId = satIdMap.get(file.getName().split("_")[0]);
                if (ObjectUtil.isNotNull(satelliteId)) {
                    try {
                        new DataTransmissionHandler(satelliteId.longValue(), IdUtil.getSnowflakeNextId(), file.getPath(),
                                file.getPath().replaceAll("\\.dat", cn.hutool.core.util.StrUtil.EMPTY) + File.separator).handleFile();
                    } catch (Exception e) {
                       throw new InvalidParamException(e);
                    }
                }
            }
        });

    }

    @Test
    public void fixTransmissionParseConfig() {

        dataTransmissionFrameConfigService.list().stream().collect(Collectors.groupingBy(BDataTransmissionFrameConfig::getSatelliteId)).forEach((satelliteId, configList) -> {
            BSatellite satellite = satelliteService.getById(satelliteId);

            DataTransmissionParseConfig parseConfig = new DataTransmissionParseConfig();

            /* 配置类分组 */
            Map<String, BDataTransmissionFrameConfig> handleTypeFrameConfigsMap = configList.stream()
                    .collect(Collectors.toMap(BDataTransmissionFrameConfig::getName, e -> e));

            BDataTransmissionFrameConfig 同步头 = handleTypeFrameConfigsMap.get("同步头");
            BDataTransmissionFrameConfig 版本号 = handleTypeFrameConfigsMap.get("版本号");
            BDataTransmissionFrameConfig 航天器标识符 = handleTypeFrameConfigsMap.get("航天器标识符");
            BDataTransmissionFrameConfig 虚拟信道标识符 = handleTypeFrameConfigsMap.get("虚拟信道标识符");
            BDataTransmissionFrameConfig VCDU计数器 = handleTypeFrameConfigsMap.get("VCDU计数器");
            BDataTransmissionFrameConfig 回放标识 = handleTypeFrameConfigsMap.get("回放标识");
            BDataTransmissionFrameConfig 保留位 = handleTypeFrameConfigsMap.get("保留位");
            BDataTransmissionFrameConfig 回放地址 = handleTypeFrameConfigsMap.get("回放地址");
            BDataTransmissionFrameConfig 备用位 = handleTypeFrameConfigsMap.get("备用位");
            BDataTransmissionFrameConfig 流位数据指针 = handleTypeFrameConfigsMap.get("流位数据指针");
            BDataTransmissionFrameConfig BPDU位流数据域 = handleTypeFrameConfigsMap.get("BPDU位流数据域");
            BDataTransmissionFrameConfig VCDU差错控制域 = handleTypeFrameConfigsMap.get("VCDU差错控制域");
            BDataTransmissionFrameConfig LDPC校验符号域 = handleTypeFrameConfigsMap.get("LDPC校验符号域");
            BDataTransmissionFrameConfig 数传帧长度 = handleTypeFrameConfigsMap.get("数传帧长度");

            parseConfig.setFrameLen(Integer.valueOf(数传帧长度.getHandleDetail()));
            parseConfig.setAddressFrameNum(64);
            parseConfig.setChannelCountCarryVal(16777216L);
            List<DataTransmissionFrameField> fields = new ArrayList<>();
            fields.add(new DataTransmissionFrameField(同步头.getName(), 同步头.getBitLength(), DataTransmissionFieldTypeEnum.FIXED_VALUE, 同步头.getHandleDetail()));
            fields.add(new DataTransmissionFrameField(版本号.getName(), 版本号.getBitLength(), DataTransmissionFieldTypeEnum.FIXED_VALUE, 版本号.getHandleDetail()));
            fields.add(new DataTransmissionFrameField(航天器标识符.getName(), 航天器标识符.getBitLength(), DataTransmissionFieldTypeEnum.FIXED_VALUE, 航天器标识符.getHandleDetail()));
            fields.add(new DataTransmissionFrameField(虚拟信道标识符.getName(), 虚拟信道标识符.getBitLength(), DataTransmissionFieldTypeEnum.CHANNEL, 虚拟信道标识符.getHandleDetail()));
            fields.add(new DataTransmissionFrameField(VCDU计数器.getName(), VCDU计数器.getBitLength(), DataTransmissionFieldTypeEnum.CHANNEL_COUNT, VCDU计数器.getHandleDetail()));
            fields.add(new DataTransmissionFrameField(回放标识.getName(), 回放标识.getBitLength(), DataTransmissionFieldTypeEnum.RETRANSMIT_FLAG, 回放标识.getHandleDetail()));
            fields.add(new DataTransmissionFrameField(保留位.getName(), 保留位.getBitLength(), DataTransmissionFieldTypeEnum.FIXED_VALUE, 保留位.getHandleDetail()));
            if (ObjectUtil.isNotNull(回放地址)) {
                fields.add(new DataTransmissionFrameField(回放地址.getName(), 回放地址.getBitLength(), DataTransmissionFieldTypeEnum.RETRANSMIT_ADDRESS, 回放地址.getHandleDetail()));
            }
            fields.add(new DataTransmissionFrameField(备用位.getName(), 备用位.getBitLength(), DataTransmissionFieldTypeEnum.FIXED_VALUE, 备用位.getHandleDetail()));
            fields.add(new DataTransmissionFrameField(流位数据指针.getName(), 流位数据指针.getBitLength(), null, 流位数据指针.getHandleDetail()));
            fields.add(new DataTransmissionFrameField(BPDU位流数据域.getName(), BPDU位流数据域.getBitLength(), DataTransmissionFieldTypeEnum.CHANNEL_DATA, BPDU位流数据域.getHandleDetail()));
            fields.add(new DataTransmissionFrameField(VCDU差错控制域.getName(), VCDU差错控制域.getBitLength(), DataTransmissionFieldTypeEnum.ERROR_CONTROL_CODE, VCDU差错控制域.getHandleDetail()));
            fields.add(new DataTransmissionFrameField(LDPC校验符号域.getName(), LDPC校验符号域.getBitLength(), null, LDPC校验符号域.getHandleDetail()));
            parseConfig.setFields(fields);
            log.info("{} 的数传配置==>>> {}", satellite.getCnName(), JacksonUtil.toJsonString(parseConfig));
            satellite.setDataTransmissionParseConfig(JacksonUtil.toJsonString(parseConfig));
            satelliteService.updateById(satellite);
        });

    }
}
