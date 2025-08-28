package com.ht.cloud.handle;

import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.io.FileUtil;
import com.ht.cloud.handle.thread.Hn1ImageThread;
import com.ht.cloud.handle.thread.factory.BlockingQueueThreadPool;
import com.ht.cloud.model.bo.BandDataInfo;
import com.ht.cloud.model.bo.BandTiffInfo;
import com.ht.cloud.model.bo.DataTransFileInfo;
import com.ht.cloud.model.bo.ImageConfig;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.HnHandleTypeEnum;
import com.ht.cloud.utils.ByteUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 后面可以改多线程实现
 */
@Slf4j
public class Hn01ImageProcessor extends ImageProcessor {

    public Hn01ImageProcessor(BSatellite satellite, DataTransFileInfo fileInfo) {
        super(satellite, fileInfo);
    }

    private int READ_SIZE = 3200, COMPLET_ASSIST = 64 * 512 * 2,
            IMAGE_INDEX = 1, SPLIT_SIZE = 0, IMAGE_COUNT = 0;

    private ImageConfig imageConfig;


    private String syncHeader = "165790EB",
            hdrData = "HDR_DATA",
            HANDLE_START_FMT = "%s_START",
            HANDLE_END_FMT = "%s_END";

    private InputStream in = null;
    private Map<String, String> handleMark = new HashMap<>();

    @Override
    public void startParse() {
        init();
        File dataFile = FileUtil.file(fileInfo.getSroucePath());
        if (!dataFile.exists()) {
            log.info("{} 不存在", dataFile);
            return;
        }
        String fileName = dataFile.getName();
        int datIndex = fileName.indexOf(".dat");
        IMAGE_INDEX = Integer.valueOf(fileName.substring(datIndex - 1, datIndex));
        int byteIndex = 0;
        TimeInterval timer = DateUtil.timer();
        try {
            log.info("{} 开始解析", dataFile);
            // 一次读多个字节,这里读到的是12Bit,需要转16Bit  16/4*3
            byte[] byteContent = new byte[READ_SIZE];
            in = new FileInputStream(dataFile);
            while ((byteIndex = in.read(byteContent)) != -1) {
                String hexData = ByteUtil.toHex(byteContent);
                /*匹配辅助文件开始的位置*/
                int headerIndex = hexData.indexOf(syncHeader);
                if (headerIndex == -1) {
                    continue;
                }
                hexData = hexData.substring(headerIndex);
                if (hexData.length() != READ_SIZE * 2) {
                    hexData = hexData.concat(addRead(READ_SIZE - (hexData.length() / 2)));
                }
                validateCount(hexData.substring(8, 16), hdrData);
                handleHexData(StrUtil.subWithLength(hexData, 16, 3191 * 2));
                byteContent = new byte[READ_SIZE];
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException e1) {
                }
            }
        }
        log.info("读取完成耗时 {} S....", timer.intervalSecond());
    }

    private String addRead(int length) throws Exception {
        byte[] apendByteContent = new byte[length];
        in.read(apendByteContent);
        return ByteUtil.toHex(apendByteContent);
    }

    /**
     * 数传传输包包计数 4字节
     * 数据传输帧     3191字节
     * 校验和        1个字节
     */
    private HnHandleTypeEnum currHandle = null;
    private StringBuilder dataBuff = new StringBuilder();
    private Map<String, Integer> handlePos = new HashMap<>();
//    private int startPos = -1,endPos=-1,endMarkPos=0;

    private String getStartKey(HnHandleTypeEnum handle) {
        return String.format(HANDLE_START_FMT, handle.name());
    }

    private String getEndKey(HnHandleTypeEnum handle) {
        return String.format(HANDLE_END_FMT, handle.name());
    }

    private void handleHexData(String hexData) throws Exception {
        for (HnHandleTypeEnum handle : HnHandleTypeEnum.values()) {
            String startKey = getStartKey(handle),
                    endKey = getEndKey(handle),
                    startMark = handleMark.get(startKey),
                    endMark = handleMark.get(endKey);
            if (handlePos.isEmpty() && null == handlePos.get(startMark)) {
                if (dataBuff.length() > 0) {
                    hexData = hexData + dataBuff.toString();
                    dataBuff.setLength(0);
                }
                int startPos = hexData.indexOf(startMark);
                if (startPos < 0) {
                    continue;
                }
                // 丢弃标记头无用数据
                hexData = hexData.substring(startPos);
                handlePos.put(startKey, 0);
                handlePos.put(endKey, 0);
            } else if (!handlePos.isEmpty()) {
                if (null == handlePos.get(startKey)) {
                    continue;
                }
            }
            dataBuff.append(hexData);
            int endPos = hexData.indexOf(endMark);
            if (endPos < 0) {
                handlePos.put(endKey, handlePos.get(endKey) + hexData.length());
                return;
            } else {
                currHandle = handle;
                int endMarkPos = handlePos.get(endKey) + endPos + endMark.length(),
                        startMarkPos = handlePos.get(startKey);
                String handleHexData = dataBuff.substring(handlePos.get(startKey) + 16, endMarkPos - 8),
                        countHexData = dataBuff.substring(startMarkPos, startMarkPos + 16);
                validateCount(countHexData, currHandle.name());
                dataBuff.delete(handlePos.get(startKey), endMarkPos);
//               log.info("{}==={}",currHandle.name(),handleHexData.length());
                handlePos.clear();
                switch (currHandle) {
                    case IMAGE_DATA:
                        handleImageData(handleHexData);
                        break;
                    case SLICE_DATA:
                        handleSlicetData();
                        break;
                    default:
                        /*相机辅助数据 64*512字节*/
                        handleAssistData();
                        break;
                }
            }
            return;
        }
    }

    private Map<String, Long> dataCount = new HashMap<>();

    private void validateCount(String hexData, String mapKey) {
        Long pckCount = Long.parseLong(StrUtil.subWithLength(hexData, 0, 4 * 2), 16);
        Long prePckCount = dataCount.get(mapKey);
        if (prePckCount == 0) {
            dataCount.put(mapKey, pckCount);
            return;
        }
        if (pckCount - prePckCount > 1) {
            log.error("{} 数据帧缺失{}==={}", mapKey, pckCount, prePckCount);
            dataCount.put(mapKey, pckCount);
        } else {
            dataCount.put(mapKey, pckCount++);
        }

    }

    private BandDataInfo getBandInfo() {
        BandDataInfo bandDataInfo = new BandDataInfo(1);
        BandTiffInfo bandTiffInfo = new BandTiffInfo(imageConfig.getWidth(), imageConfig.getHeight(), imageConfig.getRepeatHeight());
        bandDataInfo.setTiffInfo(bandTiffInfo);
        bandDataInfo.setImageCount(IMAGE_COUNT);
        bandDataInfo.getHexDataList().addAll(hexDataList);
        hexDataList.clear();
        return bandDataInfo;
    }

    private List<String> hexDataList = new ArrayList<>();

    private void handleImageData(String handleHexData) throws Exception {
        hexDataList.add(handleHexData);
        if (hexDataList.size() >= SPLIT_SIZE) {
            IMAGE_COUNT++;
            log.info("add one thread {}", IMAGE_COUNT);
            BandDataInfo bandDataInfo = getBandInfo();
            BlockingQueueThreadPool.getInstance().execute(new Hn1ImageThread(bandDataInfo, imageConfig, satellite, IMAGE_INDEX));
        }
    }

    private void handleSlicetData() {
        // 暂未做处理
        dataBuff.setLength(0);
    }

    private void handleAssistData() {
        // 暂未做处理
        dataBuff.setLength(0);
    }

    private void init() {
        String val = "{\"width\":23360,\"height\":23040,\"tiffNameFormat\":\"%s_%03d_%02d.tif\",\"swidth\":2528,\"srepeatHeight\":750,\"sheight\":3000}";
        this.imageConfig = JacksonUtil.parseObject(val, ImageConfig.class);
        for (HnHandleTypeEnum enums : HnHandleTypeEnum.values()) {
            dataCount.put(enums.name(), 0L);
        }
        dataCount.put(hdrData, 0L);
        this.imageConfig.setOutPath(fileInfo.getOutPath());
        handleMark.put(String.format(HANDLE_START_FMT, HnHandleTypeEnum.ASSIST_DATA.name()), "FA3C55AA");
        handleMark.put(String.format(HANDLE_END_FMT, HnHandleTypeEnum.ASSIST_DATA.name()), "FA3C6699");
        handleMark.put(String.format(HANDLE_START_FMT, HnHandleTypeEnum.IMAGE_DATA.name()), "FA3C2ED3");
        handleMark.put(String.format(HANDLE_END_FMT, HnHandleTypeEnum.IMAGE_DATA.name()), "FA3C2EDA");
        handleMark.put(String.format(HANDLE_START_FMT, HnHandleTypeEnum.SLICE_DATA.name()), "FA3CE6D5");
        handleMark.put(String.format(HANDLE_END_FMT, HnHandleTypeEnum.SLICE_DATA.name()), "FA3CE6DC");
        SPLIT_SIZE = imageConfig.getHeight() / 512;
    }

}
