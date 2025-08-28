package com.ht.cloud.handle;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.handle.thread.Hn1ImageThread;
import com.ht.cloud.handle.thread.factory.BlockingQueueThreadPool;
import com.ht.cloud.model.bo.BandDataInfo;
import com.ht.cloud.model.bo.BandTiffInfo;
import com.ht.cloud.model.bo.DataTransFileInfo;
import com.ht.cloud.model.bo.ImageConfig;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.RadixEnum;
import com.ht.cloud.util.FfmpegUtil;
import com.ht.cloud.util.FileUtils;
import com.ht.cloud.util.ServiceUtil;
import com.ht.cloud.utils.*;
import lombok.extern.slf4j.Slf4j;
import org.opencv.core.Core;
import org.opencv.core.Mat;
import org.opencv.imgcodecs.Imgcodecs;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 后面可以改多线程实现
 */
@Slf4j
public class Hn02ImageProcessor extends ImageProcessor {

    public Hn02ImageProcessor(BSatellite satellite, DataTransFileInfo fileInfo) {
        super(satellite, fileInfo);
    }

    private static Map<String, String> imageModel = new HashMap<>();
    private static Map<String, String> wordkModel = new HashMap<>();
    private static Map<String, String> zipModel = new HashMap<>();

    static {
        imageModel.put("A", "正常成像");
        imageModel.put("5", "测试模式");

        wordkModel.put("0", "推扫模式");
        wordkModel.put("1", "滑动模式");
        wordkModel.put("2", "视频模式");
        wordkModel.put("3", "焦面测试静态图");
        wordkModel.put("4", "焦面测试动态图");
        wordkModel.put("5", "控制器测试静态图");
        wordkModel.put("6", "控制器测试动态图");

        zipModel.put("A0", "不压缩");
        zipModel.put("A5", "H.264压缩");
        zipModel.put("AA", "JPEG2000压缩");
    }

    private static ConcurrentHashMap<Integer, Integer> pngCount = new ConcurrentHashMap<>();
    private static ConcurrentHashMap<String, Integer> pngLockMap = new ConcurrentHashMap<>();


    private int READ_SIZE = 1040,
            RANDOM = 0, SPLIT_SIZE = 0, IMAGE_COUNT = 0,
            AA0 = 125 * 2, AA1 = 350 * 2, A52 = 350 * 2, pckCount = 0, byteIndex = 0;

    private ImageConfig imageConfig;


    private String syncHeader = "165790EB",
            assistSyncHeader = "1ACFFC7D",
            imageSyncHeader1 = "5544332C",
            imageSyncHeader2 = "AA99554A",
            imageEndHeader = "FFD9",
            xorSyncHeader = "5544332C",
            XOR_KEY1 = "AABBCCDDEE445566",
            XOR_KEY2 = "5566AABBCCDDEE44",
            TEMP_PATH = "",
            TEMP_PATH_FMT = "",
            VIDEO_OUT_PATH = "";

    private InputStream in = null;

    @Override
    public void startParse() {
        init();
        File dataFile = FileUtil.file(fileInfo.getSroucePath());
        if (!dataFile.exists()) {
            log.info("{} 不存在", dataFile);
            return;
        }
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

                if (hexData.length() < READ_SIZE * 2) {
                    hexData = hexData.concat(addRead(READ_SIZE - (hexData.length() / 2)));
                }
                String currModel = StrUtil.subWithLength(hexData, 4 * 2, 2 * 2);
                String hexInfoData = StrUtil.subWithLength(hexData, 0, 15 * 2);
                validateCount(hexInfoData, currModel);
                Integer compressionChip = Integer.parseInt(StrUtil.subWithLength(hexInfoData, 8 * 2, 2 * 1), 16) % 4;
                int validLength = Integer.parseInt(StrUtil.subWithLength(hexInfoData, 9 * 2, 2 * 2), 16);
                String hexDtlData = StrUtil.subWithLength(hexData, 15 * 2, validLength * 2);
                handleHexData(currModel, compressionChip, hexDtlData);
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
        while (!pngLockMap.isEmpty()) {

        }
        mergeA5Data();
        log.info("读取完成耗时 {} S....", timer.intervalSecond());
    }

    private void handleHexData(String currModel, int compressionChip, String hexDtlData) {
        String modelKey = currModel + "_" + compressionChip;
        StringBuilder dataBuff = builderMap.get(modelKey);
        if (ObjectUtil.isEmpty(dataBuff)) {
            dataBuff = new StringBuilder();
            builderMap.put(modelKey, dataBuff);
        }
        dataBuff.append(hexDtlData);
        switch (currModel) {
            // 推扫 JPEG2000压缩
            case "A0AA":
            case "50AA":
                handleHexDataIng(currModel, compressionChip, dataBuff, AA0);
                break;
            // 滑动 JPEG2000压缩
            case "A1AA":
            case "51AA":
                handleHexDataIng(currModel, compressionChip, dataBuff, AA1);
                break;
            default:
                // 视频 H.264压缩
                handleHexDataIng(currModel, compressionChip, dataBuff, A52);
                break;
        }
    }

    private String addRead(int length) throws Exception {
        byte[] apendByteContent = new byte[length];
        byteIndex = in.read(apendByteContent);
        return ByteUtil.toHex(apendByteContent);
    }

    private Map<String, StringBuilder> builderMap = new HashMap<>();

    private Map<Integer, Integer> a5CountMap = new HashMap<>();


    /**
     * 解析出图像数据
     *
     * @param compressionChip
     * @param hexData
     */
    private void handleHexDataIng(String currModel, int compressionChip, StringBuilder dataBuff, int dataLength) {

        List<Integer> posList = RegexUtil.getPosList(assistSyncHeader, dataBuff.toString());
        if (CollectionUtil.isNotEmpty(posList)) {
            if (posList.size() < 2) {
                // 这里等待输出完整
                return;
            }
            for (int index = 0; index < posList.size() - 1; index++) {
                int startIndex = posList.get(index),
                        endIndex = (index + 1) >= posList.size() ? dataBuff.length() : posList.get(index + 1);
                // 不需要辅助头
                String imageData = dataBuff.substring(startIndex, endIndex);
                int dataIndex = Integer.parseInt(StrUtil.subWithLength(imageData, 5 * 2, 2 * 2), 16);
                // 尾部相同。。即完整数据包
                String assist = StrUtil.subWithLength(imageData, 0, dataLength);
                handleAssistData(assist);
                if (imageData.length() > dataLength) {
                    String imageHexData = StrUtil.subWithLength(imageData, dataLength, endIndex);
                    switch (currModel) {
                        // JPEG2000压缩
                        case "A0AA":
                        case "50AA":
                        case "A1AA":
                        case "51AA":
                            handleImageDataAA(imageHexData);
                            break;
                        default:
                            // 视频 H.264压缩
                            handleImageDataA5(imageHexData, compressionChip, dataIndex);
                            break;
                    }
                }
            }
            dataBuff.delete(0, posList.get(1));
        } else {
            dataBuff.setLength(0);
        }
    }

    /**
     * 输出多个文件，转MP4,
     * 需要临时文件，放置多个数据源文件夹，便于用包头做联合合并
     *
     * @param imageHexData
     * @param compressionChip
     */
    private void handleImageDataA5(String imageHexData, int compressionChip, int dataIndex) {
        if (compressionChip == 0) {
            log.info("==>>>{}", dataIndex);
        }
        if (dataIndex > 0) {
            return;
        }
        Integer cacheCount = a5CountMap.get(compressionChip);
        if (ObjectUtil.isNull(cacheCount)) {
            cacheCount = 0;
        }
        cacheCount++;
        final Integer fCacheCount = cacheCount;
        a5CountMap.put(compressionChip, cacheCount);
        BlockingQueueThreadPool.getBlock10().execute(() -> {
            TimeInterval time = DateUtil.timer();
            String lockKey = "" + compressionChip + "_" + fCacheCount;
            pngLockMap.put(lockKey, 1);
            String imageData = CalculateUtil.xor(imageHexData, RadixEnum.HEX, XOR_KEY1, RadixEnum.HEX, RadixEnum.HEX);
            String filePath = String.format(TEMP_PATH_FMT, compressionChip, fCacheCount, "dat");
            FileUtil.writeBytes(HexUtil.hexToBytes(imageData), filePath);
            String mp4Path = filePath.substring(0, filePath.length() - 4).concat(".mp4");
            FfmpegUtil.transferMp4(filePath, mp4Path);
            String pngPath = filePath.substring(0, filePath.length() - 4).concat(".png");
            FfmpegUtil.extractPng(mp4Path, pngPath);
            Integer checkCount = pngCount.get(compressionChip);
            if (ObjectUtil.isEmpty(checkCount)) {
                checkCount = 0;
            }
            checkCount = checkCount + 1;
            pngCount.put(compressionChip, checkCount);
            pngLockMap.remove(lockKey);
            log.info("耗时{}s", time.intervalSecond());
        });
    }

    /**
     * 找到临时文件夹，做文件对比合并
     */
    private void mergeA5Data() {
        if (pngCount.isEmpty()) {
            return;
        }
        log.info("开始合并PNG");
        String tempVideoPath = TEMP_PATH + File.separator + "Video";
        FileUtils.checkFolder(tempVideoPath);
        for (Integer curPckCount : pngCount.keySet()) {
            /* 数据必须完整*/
            if (pngCount.get(curPckCount) > 3) {
                Mat png1Mat = Imgcodecs.imread(String.format(TEMP_PATH_FMT, 1, curPckCount, "png"));
                Mat png2Mat = Imgcodecs.imread(String.format(TEMP_PATH_FMT, 2, curPckCount, "png"));
                Mat png3Mat = Imgcodecs.imread(String.format(TEMP_PATH_FMT, 3, curPckCount, "png"));
                Mat png4Mat = Imgcodecs.imread(String.format(TEMP_PATH_FMT, 4, curPckCount, "png"));
                Mat mergeMat = new Mat(), flipMat = new Mat();
                List<Mat> matList = new ArrayList<>();
                matList.add(png1Mat);
                matList.add(png2Mat);
                matList.add(png3Mat);
                matList.add(png4Mat);
                Core.vconcat(matList, mergeMat);
                Core.flip(mergeMat, flipMat, -1);
                Imgcodecs.imwrite(tempVideoPath + File.separator + String.format("%05d.png", curPckCount), flipMat);
            }
        }
        log.info("开始生成AVI");
        String regexp = tempVideoPath + File.separator + "%05d.png",
                outPath = VIDEO_OUT_PATH + File.separator + new File(fileInfo.getOutPath()).getName() + ".avi";
        FfmpegUtil.mergeAvi(regexp, outPath);

        log.info("开始清理临时文件");
        FileUtils.clean(TEMP_PATH);
    }

    private Map<String, Integer> dataCount = new HashMap<>();
    private Map<String, String> dataCountDesc = new HashMap<>();

    private void validateCount(String hexData, String mapKey) {
        pckCount = Integer.parseInt(StrUtil.subWithLength(hexData, 6 * 2, 2 * 2), 16);
        int prePckCount = dataCount.get(mapKey);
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

    private StringBuilder imageAreaBuff = new StringBuilder();
    private List<String> hexDataList = new ArrayList<>();

    /**
     * @param handleHexData
     */
    private void handleImageDataAA(String handleHexData) {
        imageAreaBuff.append(handleHexData);
        List<Integer> posList = RegexUtil.getPosList(imageSyncHeader1, imageAreaBuff.toString());
        posList.addAll(RegexUtil.getPosList(imageSyncHeader2, imageAreaBuff.toString()));
        if (CollectionUtil.isNotEmpty(posList)) {
            posList.sort(Integer::compareTo);
            StringBuilder jpgData = new StringBuilder();
            posList.forEach(pos -> {
                String imageData = imageAreaBuff.substring(pos, pos + 1024);
                String useXorKey = xorSyncHeader.equals(imageData.substring(0, 8)) ? XOR_KEY1 : XOR_KEY2;
                imageData = CalculateUtil.xor(imageData, RadixEnum.HEX, useXorKey, RadixEnum.HEX, RadixEnum.HEX);
                int endPos = imageData.indexOf(imageEndHeader);
                if (endPos > -1) {
                    jpgData.append(imageData, 0, endPos + imageEndHeader.length());
                    generateTiff(jpgData.toString());
                } else {
                    jpgData.append(imageData);
                }
            });
            imageAreaBuff.delete(posList.get(0), posList.get(posList.size() - 1));
        }
    }

    private void generateTiff(String handleHexData) {
        hexDataList.add(handleHexData);
        if (hexDataList.size() >= SPLIT_SIZE) {
            IMAGE_COUNT++;
            log.info("add one thread {}", IMAGE_COUNT);
            BandDataInfo bandDataInfo = getBandInfo();
            BlockingQueueThreadPool.getInstance().execute(new Hn1ImageThread(bandDataInfo, imageConfig, satellite, RANDOM));
        }
    }

    private void handleAssistData(String assist) {
        // 暂未做处理
    }

    private void init() {
        ServiceUtil.loadOpencv();

        String val = "{\"width\":3960,\"height\":6400,\"tiffNameFormat\":\"%s_%03d_%02d.tif\",\"swidth\":2528,\"srepeatHeight\":750,\"sheight\":3000}";
        this.imageConfig = JacksonUtil.parseObject(val, ImageConfig.class);

        TEMP_PATH = ServiceUtil.instance.tempPath + File.separator + new File(fileInfo.getOutPath()).getName();
        TEMP_PATH_FMT = TEMP_PATH + File.separator + "%s" + File.separator + "%05d.%s";
        FileUtils.checkFolder(TEMP_PATH + File.separator + 0);
        FileUtils.checkFolder(TEMP_PATH + File.separator + 1);
        FileUtils.checkFolder(TEMP_PATH + File.separator + 2);
        FileUtils.checkFolder(TEMP_PATH + File.separator + 3);

        VIDEO_OUT_PATH = fileInfo.getOutPath() + File.separator + "Video";
        FileUtils.checkFolder(VIDEO_OUT_PATH);
        imageModel.forEach((k, v) -> {
            wordkModel.forEach((k1, v1) -> {
                zipModel.forEach((k2, v2) -> {
                    String key = k.concat(k1).concat(k2),
                            desc = v.concat("_").concat(v1).concat("_").concat(v2);
                    dataCount.put(key, 0);
                    dataCountDesc.put(key, desc);
                });
            });
        });
        RANDOM = new Random().nextInt(9);
        this.imageConfig.setOutPath(fileInfo.getOutPath());
        SPLIT_SIZE = imageConfig.getHeight() / 64;
    }

}
