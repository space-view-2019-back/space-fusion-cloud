package com.ht.cloud.dataHandler;

import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.io.FastByteBuffer;
import com.ht.cloud.model.bo.datatransmission.DataTransmissionFrameField;
import com.ht.cloud.model.bo.datatransmission.DataTransmissionParseConfig;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.enums.DataTransmissionFieldTypeEnum;
import com.ht.cloud.util.ServiceUtil;
import com.sf.core.utils.ArrayUtil;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: 数传数据解析基类
 * @author: JiachengLai
 * @create: 2021-07-19
 **/

@Slf4j
@Getter
@Setter
public class BaseDataTransmissionHandler {

    /**
     * 卫星id
     */
    protected Long satelliteId;

    /**
     * 数传任务id
     */
    protected Long dataTransmissionTaskId;

    /**
     * 数传任务对象
     */
    protected BDataTransmissionTask dataTransmissionTask;

    /**
     * 数传帧格式
     */
    protected DataTransmissionParseConfig parseConfig;

    /**
     * 虚拟信道Map
     * key-channelCode 虚拟信道标识符
     * value-channelName 虚拟信道标识符名称
     */
    protected Map<String, String> channelCodeNameMap;

    /**
     * 数传帧长度
     */
    protected Integer frameLength;

    public BaseDataTransmissionHandler(Long satelliteId, Long dataTransmissionTaskId) {
        this.satelliteId = satelliteId;
        this.dataTransmissionTaskId = dataTransmissionTaskId;
        this.dataTransmissionTask = ServiceUtil.serviceUtil.dataTransmissionTaskService.getById(dataTransmissionTaskId);
        this.parseConfig = JacksonUtil.parseObject(ServiceUtil.serviceUtil.satelliteService.getById(satelliteId).getDataTransmissionParseConfig(), DataTransmissionParseConfig.class);
        this.channelCodeNameMap = parseConfig.getChannelMap();
        this.frameLength = parseConfig.getFrameLen();
    }

    /**
     * 数传文件提取数传帧（去除杂乱数据）
     */
    public void fastExtract(Long satelliteId, String inputPath, String outputPath) throws Exception {
        log.info("文件{}准备进行数传文件预处理...{}", inputPath, outputPath);
        TimeInterval timer = DateUtil.timer();

        Map<String, DataTransmissionFrameField> frameFieldMap = parseConfig.getTypeFieldsMap().get(DataTransmissionFieldTypeEnum.FIXED_VALUE).stream().collect(Collectors.toMap(item -> item.getName(), e -> e));
        DataTransmissionFrameField syncCodeConfig = frameFieldMap.get("同步头"),
                versionConfig = frameFieldMap.get("版本号"),
                satCodeConfig = frameFieldMap.get("航天器标识符");

        byte[] frameHeader = HexUtil.binToBytes(syncCodeConfig.getDetail()
                + versionConfig.getDetail() + satCodeConfig.getDetail().substring(0, 6));
        int frameHeaderLen = frameHeader.length;

        int frameLen = parseConfig.getFrameLen();
        int frameLenExceptHeader = frameLen - frameHeaderLen;

        File inputFile = new File(inputPath);
        BufferedInputStream inputStream = new BufferedInputStream(new FileInputStream(inputFile));
        BufferedOutputStream outputStream = new BufferedOutputStream(new FileOutputStream(outputPath));

        FastByteBuffer frameBuffer = new FastByteBuffer();

        byte[] dataBuf = new byte[frameLen];
        byte[] restBuf = new byte[]{};
        while (inputStream.read(dataBuf) != -1) {
            int matchedHeaderCount = 0; // 符合头计数
            dataBuf = ArrayUtil.addAll(restBuf, dataBuf);
            int dataBufLen = dataBuf.length;
            restBuf = new byte[]{};
            for (int handleIndex = 0; handleIndex < dataBufLen; handleIndex++) {
                /* 如果还在寻找帧头 */
                if (matchedHeaderCount != frameHeaderLen) {
                    /* 如果剩余的数据不够存放一个头了，直接数据留给下一帧 */
                    if ((dataBufLen - handleIndex) < frameHeaderLen) {
                        restBuf = Arrays.copyOfRange(dataBuf, handleIndex, dataBufLen);
                        // log.info("剩余数据不够存放帧头：{}", ByteUtil.toHex(restBuf));
                        break;
                    }

                    /* 帧头匹配 */
                    if (dataBuf[handleIndex] == frameHeader[matchedHeaderCount]) {
                        /* 匹配成功+1，直到匹配完全 */
                        matchedHeaderCount++;
                        if (matchedHeaderCount != frameHeaderLen) {
                            continue;
                        }
                    } else {
                        /* 但凡匹配失败，置0 */
                        matchedHeaderCount = 0;
                        continue;
                    }
                }

                /* 已经找到帧头了，查看剩余长度 */
                int remainingDataLen = dataBufLen - handleIndex;
                if (remainingDataLen >= frameLenExceptHeader) {
                    /* 剩余长度足够存放数据域 */
                    frameBuffer.append(frameHeader).append(Arrays.copyOfRange(dataBuf, handleIndex + 1, handleIndex + 1 + frameLenExceptHeader));
                    handleIndex = handleIndex + frameLenExceptHeader;
                    outputStream.write(frameBuffer.toArray());
                    // log.info("匹配到帧{}", ByteUtil.toHex(frameBuffer.toArray()));
                    frameBuffer.reset();
                    matchedHeaderCount = 0;
                    continue;
                } else {
                    /* 剩余长度不够存放数据域，直接把当前数据留给下次读文件 */
                    restBuf = Arrays.copyOfRange(dataBuf, handleIndex - frameHeaderLen + 1, dataBufLen);
                    // log.info("数据{}留给下一帧", ByteUtil.toHex(restBuf));
                    break;
                }
            }
        }
        outputStream.flush();
        outputStream.close();
        inputStream.close();

        double costMs = timer.intervalMs();
        double handleSpeed = (inputFile.length() / 1024.0 / 1024) / (costMs / 1000.0);
        log.info("文件{},预处理完成,耗时：{}ms,处理速度{}MB/s,处理20GB文件预计耗时{}s", inputFile, costMs, handleSpeed, 20 * 1024.0 / handleSpeed);
    }
}
