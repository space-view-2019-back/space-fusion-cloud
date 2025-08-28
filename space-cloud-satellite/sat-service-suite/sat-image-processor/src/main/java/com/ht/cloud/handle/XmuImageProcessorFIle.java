package com.ht.cloud.handle;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.CharsetUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.RocketMQGlobalConstant;
import com.ht.cloud.constant.SatGlobalConstant;
import com.ht.cloud.model.bo.*;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.vo.xmn.MatrixRetVo;
import com.ht.cloud.util.*;
import com.ht.cloud.utils.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.gdal.gdal.Band;
import org.gdal.gdal.Dataset;
import org.gdal.gdal.gdal;
import org.gdal.gdalconst.gdalconst;
import org.locationtech.jts.geom.Polygon;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Size;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.springframework.data.annotation.Transient;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 后面可以改多线程实现
 */
@Slf4j
public class XmuImageProcessorFIle extends ImageProcessor {

    public XmuImageProcessorFIle(BSatellite satellite, DataTransFileInfo fileInfo) {
        super(satellite, fileInfo);
    }

    private final int BAND1 = 1, BAND2 = 2, BAND3 = 3, BAND4 = 4, BAND5 = 5, BAND6 = 6, BAND7 = 7, BAND8 = 8;
    private int CALC_LINE = 0;

    private BigDecimal b180 = BigDecimal.valueOf(180), b2 = BigDecimal.valueOf(2), curTime = BigDecimal.ONE;

    private ImageConfig imageConfig;

    private int bandArray[] = {BAND1, BAND2, BAND3, BAND4, BAND5, BAND6, BAND7, BAND8};

    private Map<Boolean, Map<Integer, Integer>> cameraStartRowMap = new HashMap<>();

    private String cacheHexData = null, stationName = "";

    // 波段号,存储每个数据包的波段数据
    private Map<Integer, Map<Integer, BandDataInfo>> bandDataMap = new HashMap<>();

    private AssistCacheData assistCacheData = new AssistCacheData();

    private int ASSIST_DAT_LENGTH = 95 * 4, ASSIST_DAT_COMPLENT_LENGTH = 44 * 12 * 2;

    private boolean isStartHandler = false, onlyXml = false, showUnMergeImg = true, isCameraA = true;

    private StringBuffer satAssistBuffer = new StringBuffer();

    private int READ_SIZE = 12 * 200;

    private org.gdal.gdal.Driver oDriver;

    private AssistCacheData getAssistCacheDataFirst() {
        return assistCacheData;
    }

    private AssistCacheData getAssistCacheDataLast() {
        return assistCacheData;
    }

    private boolean isCompleteAll(Map<Integer, BandDataInfo> curMap) {
        for (Integer bandKey : curMap.keySet()) {
            if (!curMap.get(bandKey).isComplete()) {
                return false;
            }
        }
        return true;
    }


    private BandDataInfo getRunBandData(Integer band) {
        List<Integer> imgKeys = new ArrayList<>(bandDataMap.keySet());
        imgKeys.sort((item1, item2) -> item1.compareTo(item2));
        for (Integer key : imgKeys) {
            BandDataInfo checkBand = bandDataMap.get(key).get(band);
            if (!checkBand.isComplete()) {
                return checkBand;
            }
        }
        log.error("getRunBandData ==>>>  ERROR");
        return null;
    }

    private Map<Integer, BandDataInfo> getBandDataMapFirst() {
        return bandDataMap.get(getImageKey(false, bandDataMap));
    }

    private Integer getImageKey(boolean isLast, Map<Integer, ?> maps) {
        List<Integer> imgKeys = new ArrayList<>(maps.keySet());
        imgKeys.sort((item1, item2) -> item1.compareTo(item2));
        if (isLast) {
            return imgKeys.get(imgKeys.size() - 1);
        }
        return imgKeys.get(0);
    }

    @Override
    public void startParse() {
        init();
        this.imageConfig.setOutPath(fileInfo.getOutPath());
        String syncHeader = "00FA00F30034";
        File dataFile = FileUtil.file(fileInfo.getSroucePath());
        if (!dataFile.exists()) {
            log.info("{} 不存在", dataFile);
            return;
        }
        String workModel = dataFile.getName().substring(0, 2);
        /*工作模式文件名校验*/
        if ("正Y".equals(workModel)) {
            log.info("使用相机 0A");
        } else if ("负Y".equals(workModel)) {
            log.info("使用相机 0B");
            isCameraA = false;
        } else {
            log.error("Camera参数错误！！！{}", workModel);
            return;
        }
        resetBandData();
        resetAssistCacheData();
        int byteIndex = 0;
        InputStream in = null;
        TimeInterval timer = DateUtil.timer();
        try {
            log.info("{} 开始解析", dataFile);
            // 一次读多个字节,这里读到的是12Bit,需要转16Bit  16/4*3
            byte[] byteContent = new byte[READ_SIZE];
            in = new FileInputStream(dataFile);
            while ((byteIndex = in.read(byteContent)) != -1) {
                String hexData = cacheHexData;
                /* 有缓存数据，需拼接*/
                if (StringUtils.isNotEmpty(hexData)) {
                    hexData = hexData.concat(ByteUtil.toHex(trans16Bytes(byteContent)));
                } else {
                    hexData = ByteUtil.toHex(trans16Bytes(byteContent));
                }
                /*匹配辅助文件开始的位置*/
                int headerIndex = hexData.indexOf(syncHeader);
                if (headerIndex == -1) {
                    cacheHexData = null;
                    continue;
                }
                hexData = hexData.substring(headerIndex);
                // pushLog(hexData);
                // 不足辅助文件长度,追加读取内容
                if (hexData.length() < ASSIST_DAT_LENGTH) {
                    in.read(new byte[READ_SIZE]);
                    hexData = hexData.concat(ByteUtil.toHex(trans16Bytes(byteContent)));
                }
                /* 移除高位无效数据 */
                String assHexData = transToNormalHex(StrUtil.subWithLength(hexData, 0, ASSIST_DAT_LENGTH), 4, 2);
                // 相机辅助数据 50字节*2+转发整星辅助数据 44字节*2 + 谱段号 1字节*2
                try {
                    handlerAssistData(assHexData);
                } catch (Exception e) {
                    log.error(e.getMessage(), e);
                }
                /*先缓存波段数据*/
                handlerBandData(in, StrUtil.subWithLength(assHexData, 94 * 2, 2), StrUtil.subWithLength(hexData, ASSIST_DAT_LENGTH, hexData.length() - 380));
                /*辅助数据完整，开始处理波段数据*/
                if (satAssistBuffer.length() == ASSIST_DAT_COMPLENT_LENGTH) {
                    // 拿去到当前缓存的波段数据
                    for (Integer cacheBand : bandArray) {
                        BandDataInfo bandDataInfo = getRunBandData(cacheBand);
                        if (StringUtils.isNotBlank(bandDataInfo.getContent())) {
                            generateTiff(bandDataInfo);
                        }
                    }
                    BandDataInfo band2Info = getBandDataMapFirst().get(BAND2);
                    if (isCompleteAll(getBandDataMapFirst())) {
                        startAlignBlock(band2Info);
                        resetAssistCacheData(band2Info);
                    }
                    satAssistBuffer.delete(0, satAssistBuffer.length());
                }
            }
        } catch (Exception e1) {
            e1.printStackTrace();
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException e1) {
                }
            }
        }
        log.info("读取完成耗时 {} S....", BigDecimalUtil.divide(timer.interval(), 1000).intValue());
        removeUnCompleteTiff();
        oDriver.delete();
    }

    private void startAlignBlock(BandDataInfo band2Info) {
        BigDecimal[] latLonList = null;
        try {
            latLonList = generateTiffXml(band2Info);
        } catch (Exception e) {
            log.error("XML 生成错误", e);
        }
        if (!onlyXml && !showUnMergeImg) {
            int bandX = 0, bandS = 0;
            List<Mat> mergeMatList = new ArrayList<Mat>();
            for (int band : bandArray) {
                double[][] bandData = null;
                BandDataInfo otherBand = getBandDataMapFirst().get(band);
                switch (band) {
                    case BAND1:
                    case BAND2:
                    case BAND3:
                    case BAND4:
                    case BAND5:
                    case BAND6:
                        bandS++;
                        if (BAND2 == band) {
                            bandData = ArrayUtils.getArrayByRows(MatUtil.showDataMat(band2Info.getTiffInfo().getTiffPath(), false).getMatData(),
                                    SatGlobalConstant.CUT_HEIGHT, SatGlobalConstant.CUT_HEIGHT + band2Info.getTiffInfo().getWidth());
                            mergeMatList.add(MatUtil.getLinearMatByArray(bandData, CvType.CV_8U));
                        } else {
                            bandData = new AlignBlock().startHandle(band, isCameraA, band2Info.getTiffInfo().getTiffPath(), otherBand.getTiffInfo().getTiffPath());
                            if (BAND3 == band || BAND5 == band) {
                                mergeMatList.add(MatUtil.getLinearMatByArray(bandData, CvType.CV_8U));
                            }
                        }
                        writeTiff(band2Info.getTiffInfo().getPathX(), latLonList, 6, bandS, bandData);
                        break;
                    default:
                        bandX++;
                        bandData = new AlignBlock().startHandle(band, isCameraA, band2Info.getTiffInfo().getTiffPath(), otherBand.getTiffInfo().getTiffPath());
                        writeTiff(band2Info.getTiffInfo().getPathX(), latLonList, 2, bandX, bandData);
                        break;
                }
                System.gc();
            }
            generateRGbQuickView(band2Info.getTiffInfo().getEmptyPath(), mergeMatList);
        }

    }

    private void init() {
        ServiceUtil.loadOpencv();
        gdal.AllRegister();
        gdal.SetConfigOption("GDAL_FILENAME_IS_UTF8", "YES");
        oDriver = gdal.GetDriverByName("GTiff");
        if (oDriver == null) {
            log.error(" GTiff驱动不可用！");
            return;
        }
        String val = "{\"width\":5056,\"height\":6000,\"repeatHeight\":1500,\"outPath\":\"G:\\\\out\\\\ppx\",\"fileNameFormat\":\"XMU_MSS%s_%s_%s_%s\",\"tiffNameFormat\":\"%s_%s_%03d_B0%s.tif\",\"swidth\":2528,\"srepeatHeight\":750,\"sheight\":3000}";
        this.imageConfig = JacksonUtil.parseObject(val, ImageConfig.class);
        Map<Integer, Integer> cameraA = new HashMap<>();
        String[] cameraAry = "1192, 1601, 790, 2013, 0, 2846, 200, 1223".split(",");
        for (int index = 0; index < cameraAry.length; index++) {
            cameraA.put(index + 1, Integer.valueOf(cameraAry[index].trim()));
        }
        Map<Integer, Integer> cameraB = new HashMap<>();
        String[] cameraBry = "1181, 1586, 783, 1992, 0, 2830, 201, 1216".split(",");
        for (int index = 0; index < cameraBry.length; index++) {
            cameraB.put(index + 1, Integer.valueOf(cameraBry[index].trim()));
        }
        cameraStartRowMap.put(isCameraA, cameraA);
        cameraStartRowMap.put(!isCameraA, cameraB);
        stationName = "unknown";
        if (!ObjectUtil.isEmpty(fileInfo.getStationId())) {
            BStation staEty = ServiceUtil.instance.stationService.getById(fileInfo.getStationId());
            if (!ObjectUtil.isEmpty(staEty)) {
                stationName = staEty.getEnName();
            }
        }


    }

    public static byte[] trans16Bytes(byte[] btyeArr) {
        byte[] transArr = new byte[btyeArr.length / 3 * 4];
        int tranIndex = 0;
        for (int index = 0; index < btyeArr.length; index += 3) {
            tranIndex += 4;
            transArr[tranIndex - 1] = btyeArr[index + 2];
            transArr[tranIndex - 2] = (byte) (btyeArr[index + 1] & 0x0f);
            transArr[tranIndex - 3] = (byte) (((btyeArr[index] & 0x0f) << 4) + (btyeArr[index + 1] >> 4 & 0x0f));
            transArr[tranIndex - 4] = (byte) ((btyeArr[index] >> 4 & 0x0f));
        }
        return transArr;
    }


    private void handlerBandData(InputStream in, String bandHex, String hexData) throws Exception {
        if (!isStartHandler) return;
        Integer band = Integer.valueOf(bandHex, 16);
        int bandByteSize = 0;
        /*B01-B06*/
        if (band >= 1 && band <= 6) {
            bandByteSize = 5056 * 2;
            /*B07-B08*/
        } else if (band >= 7 && band <= 8) {
            bandByteSize = 2528 * 2;
        } else {
            log.error("波段错误！！！{}", band);
            return;
        }
        int subIndex = bandByteSize - hexData.length() / 2;
        // 取多6个字节，用于取波段号
        int calcIndex = (subIndex / 4 * 3) + 12;
        // 计算剩余需要追加的字节数####
        byte[] byteContent = new byte[calcIndex];
        in.read(byteContent);
        /*这里得到的是波段数据*/
        hexData += ByteUtil.toHex(trans16Bytes(byteContent));

        String bandDataInfo = hexData.substring(0, bandByteSize * 2);
        String bandData = hexData.substring(bandByteSize * 2, bandByteSize * 2 + 4);
        String chacheData = hexData.substring(bandByteSize * 2 + 4, hexData.length());
        getRunBandData(band).appendContent(bandDataInfo);
        /*如果符合波段号，继续拿波段数据*/
        if (isBand(bandData)) {
            handlerBandData(in, bandData, chacheData);
        } else {
            cacheHexData = bandData + chacheData;
        }
    }

    private boolean isBand(String bandStr) {
        Pattern p = Pattern.compile("000[1-8]");
        Matcher m = p.matcher(bandStr);
        return m.matches();
    }

    private void checkFolder(String folderPath) {
        File file = new File(folderPath);
        if (!file.exists()) {
            file.mkdirs();
        }
        FileUtil.clean(folderPath);
    }

    private String getCurFolder() {
        return assistCacheData.getCameraDataList().get(0).getFolder(curTime);
    }


    private Dataset getDataset(BandDataInfo bandDataInfo) {
        Dataset dataset = null;
        if (!bandDataInfo.isAdd()) {
            bandDataInfo.setCameraData(getAssistCacheDataFirst().getCameraDataList().get(getAssistCacheDataFirst().getCameraDataList().size() - 1));
            BandTiffInfo tiffInfo = bandDataInfo.getTiffInfo();
            tiffInfo.setOutPath(imageConfig.getOutPath());
            tiffInfo.setFolder(getCurFolder());
            String tiffName = String.format(imageConfig.getTiffNameFormat(), isCameraA ? "0A" : "0B", tiffInfo.getFolder(), bandDataInfo.getImageCount(), bandDataInfo.getBand());
            bandDataInfo.getTiffInfo().setTiffName(tiffName);
            String folder = tiffName.substring(0, tiffName.length() - 8);
            tiffInfo.setSubFolder(folder);
            if (bandDataInfo.getBand().equals(BAND5)) {
                checkFolder(bandDataInfo.getTiffInfo().getPath());
            }
            bandDataInfo.setAdd(true);
            log.info("addFile  ==>>  {}", bandDataInfo.getTiffInfo().getTiffPath());
            dataset = oDriver.Create(bandDataInfo.getTiffInfo().getTiffPath(), bandDataInfo.getTiffInfo().getWidth(), bandDataInfo.getTiffInfo().getHeight(), 1, gdalconst.GDT_Int16);
            dataset.SetProjection(getProjection());
            bandDataInfo.setDataset(dataset);
        } else {
            dataset = bandDataInfo.getDataset();
        }
        return dataset;
    }

    private void writeRaster(double[] arr, BandDataInfo bandDataInfo) {
        Dataset dataset = getDataset(bandDataInfo);
        Band band = dataset.GetRasterBand(1);// 波段 (色彩)
        // 参数说明： 起始x 起始y x数量(行) y数量(列) 数据类型 数组
        band.WriteRaster(0, bandDataInfo.getRow(), bandDataInfo.getTiffInfo().getWidth(), 1, arr);
    }

    public static int[] hexToInt8(String hexString) {
        hexString = hexString.toLowerCase();
        final int[] intArray = new int[hexString.length() / 4];
        int index = 0;
        for (int i = 0; i < hexString.length(); i = i + 4) {
            intArray[index] = (HexUtil.hexToInt(hexString.substring(i, i + 4)) / 16) & 0xFF;
            index++;
        }
        return intArray;
    }

    private void generateTiff(BandDataInfo bandDataInfo) {
        int totalIndex = bandDataInfo.getBandRow();
        for (int index = 0; index < totalIndex; index++) {
            String bandContent = bandDataInfo.getBandContent();
            double[] arr = HexUtil.hexToDInts(bandContent);
            writeRaster(arr, bandDataInfo);
            BandDataInfo copyBandData = bandDataInfo.getCopyBandData();
            /*达到需要分幅的行数*/
            if (bandDataInfo.getRow() >= bandDataInfo.getStartCacheRow()) {
                if (null == bandDataInfo.getCopyBandData()) {
                    copyBandData = bandDataInfo.newTiff();
                    Map<Integer, BandDataInfo> curBandMap = bandDataMap.get(copyBandData.getImageCount());
                    if (CollectionUtil.isEmpty(curBandMap)) {
                        bandDataMap.put(copyBandData.getImageCount(), new HashMap<>());
                    }
                    bandDataMap.get(copyBandData.getImageCount()).put(copyBandData.getBand(), copyBandData);
                }
                writeRaster(arr, bandDataInfo.getCopyBandData());
            }
//          //超高需要新起图片
            if (bandDataInfo.getRow() >= bandDataInfo.getTiffInfo().getHeight() - 1) {
                bandDataInfo.setComplete(true);
                bandDataInfo.clearDataset();
                copyBandData.setContent(bandDataInfo.getContent());
                bandDataInfo = copyBandData;
            }
        }
    }

    private void resetAssistCacheData(BandDataInfo bandDataInfo) {
        int removeSize = bandDataInfo.getStartCacheRow();
        remove(getAssistCacheDataLast().getAttitudeDataList(), removeSize / 3);
        remove(getAssistCacheDataLast().getSensorADataList(), removeSize / 3);
        remove(getAssistCacheDataLast().getSensorBDataList(), removeSize / 3);
        remove(getAssistCacheDataLast().getCameraDataList(), removeSize);
        remove(getAssistCacheDataLast().getGnssDataList(), removeSize / 12);
        bandDataMap.remove(getImageKey(false, bandDataMap));
    }

    private <T> void remove(List<T> list, Integer size) {
        for (int index = 0; index < size; index++) {
            list.remove(0);
        }
    }

    /**
     * 获取成像时间戳的最近GNSS时间戳
     *
     * @param timestamp
     */
    private BigDecimal[] calcNeighbor(BigDecimal calcTamp, Map<BigDecimal, GnssData> gnssMap) {
        BigDecimal timestamp = calcTamp.setScale(0, BigDecimal.ROUND_FLOOR);
        BigDecimal[] timeValues = {timestamp,
                BigDecimalUtil.add(timestamp, 1),
                BigDecimalUtil.add(timestamp, -1),
                BigDecimalUtil.add(timestamp, 2),
                BigDecimalUtil.add(timestamp, -2),
                BigDecimalUtil.add(timestamp, 3),
                BigDecimalUtil.add(timestamp, -3),
                BigDecimalUtil.add(timestamp, 4),
                BigDecimalUtil.add(timestamp, -4),
                BigDecimalUtil.add(timestamp, 5),
                BigDecimalUtil.add(timestamp, -5),
                BigDecimalUtil.add(timestamp, 6)};
        int index = 0, size = 6;
        List<BigDecimal> neighbors = new ArrayList<>();
        for (BigDecimal time : timeValues) {
            if (gnssMap.get(time) != null) {
                neighbors.add(time);
                index++;
                if (index >= size) {
                    break;
                }
            }
        }
        return neighbors.toArray(new BigDecimal[neighbors.size()]);
    }

    /**
     * 使用拉格朗日插值方法模拟各时间戳的权重
     *
     * @param timestamp
     * @param neighbors
     * @return
     */

    private BigDecimal[] calcWeight(BigDecimal timestamp, BigDecimal[] neighbors) {
        BigDecimal[] weights = ArrayUtils.newArray(neighbors.length);
        for (int index = 0; index < neighbors.length; index++) {
            BigDecimal numerator = BigDecimal.ONE, denominator = BigDecimal.ONE;
            for (int subIndex = 0; subIndex < neighbors.length; subIndex++) {
                if (index == subIndex) {
                    continue;
                }
                numerator = BigDecimalUtil.multiply(numerator, BigDecimalUtil.subtract(timestamp, neighbors[subIndex]));
                denominator = BigDecimalUtil.multiply(denominator, BigDecimalUtil.subtract(neighbors[index], neighbors[subIndex]));
            }
            weights[index] = BigDecimalUtil.divide(numerator, denominator);
        }
        return weights;
    }


    private Map<BigDecimal, BigDecimal> BigDecimalTransMap(BigDecimal[] d1, BigDecimal[] d2) {
        if (d1.length != d1.length) {
            log.error("BigDecimalTransMap length error");
            return null;
        }
        Map<BigDecimal, BigDecimal> retMap = new HashMap<>();
        for (int i = 0; i < d1.length; i++) {
            retMap.put(d1[i], d2[i]);
        }
        return retMap;
    }

    /**
     * 使用拉格朗日插值法计算卫星平台瞬间的位置与速度信息
     *
     * @param timestamp
     * @param gnssMap
     * @return
     */
    private BigDecimal[] calcGNSS(BigDecimal timestamp, Map<BigDecimal, GnssData> gnssMap) {
        log.info("calcGNSS ==>> {}", timestamp);
        BigDecimal[] neighbors = calcNeighbor(timestamp, gnssMap);
        log.info("最近GNSS时间戳  ==>> {}", JacksonUtil.toJsonString(neighbors));
        BigDecimal[] weights = calcWeight(timestamp, neighbors);
        Map<BigDecimal, BigDecimal> weightDict = BigDecimalTransMap(neighbors, weights);
        // satelliteX satelliteY satelliteZ
        BigDecimal[] gnssParam = ArrayUtils.newArray(3);
        for (BigDecimal timeKey : weightDict.keySet()) {
            gnssParam[0] = BigDecimalUtil.add(gnssParam[0], BigDecimalUtil.multiply(weightDict.get(timeKey), gnssMap.get(timeKey).getSatelliteX()));
            gnssParam[1] = BigDecimalUtil.add(gnssParam[1], BigDecimalUtil.multiply(weightDict.get(timeKey), gnssMap.get(timeKey).getSatelliteY()));
            gnssParam[2] = BigDecimalUtil.add(gnssParam[2], BigDecimalUtil.multiply(weightDict.get(timeKey), gnssMap.get(timeKey).getSatelliteZ()));
        }
        return gnssParam;
    }

    /**
     * 使用球面线性插值模型模拟各矢量的权重
     *
     * @param timestamp
     * @param dataMap
     * @return
     */
    private BigDecimal[] calcSphere(BigDecimal timestamp, Map<BigDecimal, SensorData> dataMap) {
        BigDecimal[] neighbors = calcNeigh(timestamp, dataMap);
        BigDecimal timestampLeft = neighbors[0], timestampRight = neighbors[1];
        SensorData left = dataMap.get(timestampLeft), right = dataMap.get(timestampRight);
        BigDecimal summary = BigDecimalUtil.add(
                BigDecimalUtil.multiply(left.getSensor_q1(), right.getSensor_q1()),
                BigDecimalUtil.multiply(left.getSensor_q2(), right.getSensor_q2()),
                BigDecimalUtil.multiply(left.getSensor_q3(), right.getSensor_q3()),
                BigDecimalUtil.multiply(left.getSensor_q4(), right.getSensor_q4()));
        BigDecimal[] leftQ = {left.getSensor_q4(), left.getSensor_q1(), left.getSensor_q2(), left.getSensor_q3()};
        BigDecimal leftb = PythonHttpUtil.linalgNorm(leftQ);

        BigDecimal[] rightQ = {right.getSensor_q4(), right.getSensor_q1(), right.getSensor_q2(), right.getSensor_q3()};
        BigDecimal righb = PythonHttpUtil.linalgNorm(rightQ);

        summary = BigDecimalUtil.divide(summary, BigDecimalUtil.multiply(leftb, righb));

        BigDecimal theta = BigDecimalUtil.acos(summary);
        BigDecimal ratio = BigDecimalUtil.divide(BigDecimalUtil.subtract(timestamp, timestampLeft), BigDecimalUtil.subtract(timestampRight, timestampLeft));

        BigDecimal ratioLeft = BigDecimalUtil.divide(BigDecimalUtil.sin(BigDecimalUtil.subtract(BigDecimal.valueOf(1), ratio).multiply(theta)), BigDecimalUtil.sin(theta));
        BigDecimal ratioRight = BigDecimalUtil.divide(BigDecimalUtil.sin(ratio.multiply(theta)), BigDecimalUtil.sin(theta));
        BigDecimal[] ret = ArrayUtils.newArray(4);
        ret[0] = BigDecimalUtil.add(ratioLeft.multiply(left.getSensor_q4()), ratioRight.multiply(right.getSensor_q4()));
        ret[1] = BigDecimalUtil.add(ratioLeft.multiply(left.getSensor_q1()), ratioRight.multiply(right.getSensor_q1()));
        ret[2] = BigDecimalUtil.add(ratioLeft.multiply(left.getSensor_q2()), ratioRight.multiply(right.getSensor_q2()));
        ret[3] = BigDecimalUtil.add(ratioLeft.multiply(left.getSensor_q3()), ratioRight.multiply(right.getSensor_q3()));
        return ret;
    }

    private BigDecimal[] calcCorners(Map<BigDecimal, GnssData> gnssDataMap, Map<BigDecimal, SensorData> sensorDataMap) {
        List<CameraData> cameraDataList = getAssistCacheDataFirst().getCameraDataList();
        BigDecimal[] lon_lats = ArrayUtils.newArray(10);
        BigDecimal altitude = BigDecimal.ZERO;
        int line = CALC_LINE;
        int[][] coordinates = {{0, line}, {5055, line}, {5055, line + 5055}, {0, line + 5055}, {2528, line + 2528}};
        for (int index = 0; index < coordinates.length; index++) {
            int[] subCod = coordinates[index];
            CameraData cameraData = cameraDataList.get(subCod[1]);
            BigDecimal[] position = calcGNSS(cameraData.getImageTime(), gnssDataMap);
            BigDecimal[] quaternion = calcSphere(cameraData.getImageTime(), sensorDataMap);
            // lat, lon, alt
            BigDecimal[] latInfo = calcQuaternion(cameraData, cameraData.getUtcTime(), position, quaternion, altitude, subCod[0]);
            lon_lats[index * 2] = latInfo[0];
            lon_lats[index * 2 + 1] = latInfo[1];
            log.info("latInfo===>>> {},{}", latInfo[0], latInfo[1]);
        }
        return lon_lats;
    }

    /**
     * 使用星敏四元数计算物方的经纬度信息
     *
     * @return
     */
    private BigDecimal[] calcQuaternion(CameraData cameraData, BigDecimal utcTime, BigDecimal[] position, BigDecimal[] quaternion, BigDecimal altitude, int line) {
        BigDecimal[] pixel_location = imageLocate(line);
        BigDecimal[][] camera2body_trans = camera2body(cameraData.getCameraID());
        BigDecimal[][] body2sensor_trans = sensor2body(cameraData.getCameraID());
        BigDecimal[][] sensor2eci_trans = sensor2eci(quaternion);
        BigDecimal[][] eci2ecef_trans = eci2ecef(utcTime);
        BigDecimal[][] attitude_trans = ArrayUtils.dot(ArrayUtils.dot(eci2ecef_trans, sensor2eci_trans), ArrayUtils.dot(body2sensor_trans, camera2body_trans));
        BigDecimal[] attitude_vector = ArrayUtils.flatten(ArrayUtils.dot(attitude_trans, ArrayUtils.reshape(pixel_location, 3, 1)));
        BigDecimal[] target_vector = equationSolver(altitude, attitude_vector, position);
        log.info(JacksonUtil.toJsonString(attitude_trans));
        return ecef2geodetic(target_vector);
    }


    /**
     * 相机坐标系到卫星本体坐标系转换（多光谱相机安装矩阵）
     *
     * @param cameraID
     * @return
     */
    private BigDecimal[][] camera2body(String cameraID) {
        double[][] refMangles = {{0.054774, 90.039883, 90.037545},
                {89.960113, 0.040580, 89.992537},
                {89.962461, 90.007489, 0.038279}};
        BigDecimal[][] refMradians = ArrayUtils.cos(ArrayUtils.div(ArrayUtils.mul(ArrayUtils.transBigDecimalArrays(refMangles), Math.PI), b180));
        if (isCameraA) {
            double[][] cameraLangles = {{0.0606, 90.0008, 89.9394},
                    {90.0045, 5.0262, 84.9738},
                    {90.0604, 95.0262, 5.0266}};
            BigDecimal[][] cameraLradians = ArrayUtils.cos(ArrayUtils.div(ArrayUtils.mul(ArrayUtils.transBigDecimalArrays(cameraLangles), Math.PI), b180));
            return ArrayUtils.dot(refMradians, cameraLradians);
        }
        double[][] cameraRangles = {{0.0050, 89.9967, 89.9963},
                {90.0030, 5.1429, 95.1429},
                {90.0040, 84.8571, 5.1429}};
        BigDecimal[][] cameraRradians = ArrayUtils.cos(ArrayUtils.div(ArrayUtils.mul(ArrayUtils.transBigDecimalArrays(cameraRangles), Math.PI), b180));
        return ArrayUtils.dot(refMradians, cameraRradians);
    }

    /**
     * 星敏坐标系到卫星本体坐标系转换（星敏感器安装矩阵）
     *
     * @param cameraID
     * @return
     */
    private BigDecimal[][] sensor2body(String cameraID) {
        if (isCameraA) {
            double[][] sensorAangles = {{56.341858, 71.347336, 39.784218},
                    {60.204416, 150.203899, 89.840109},
                    {48.105478, 67.647334, 129.783764}};
            BigDecimal[][] cameraAradians = ArrayUtils.div(ArrayUtils.mul(ArrayUtils.transBigDecimalArrays(sensorAangles), Math.PI), b180);
            return ArrayUtils.cos(cameraAradians);
        }
        double[][] sensorBangles = {{123.053671, 70.868334, 39.517851},
                {59.644570, 30.361082, 90.531485},
                {131.964568, 67.369252, 129.512830}};
        BigDecimal[][] cameraBradians = ArrayUtils.div(ArrayUtils.mul(ArrayUtils.transBigDecimalArrays(sensorBangles), Math.PI), b180);
        return ArrayUtils.cos(cameraBradians);
    }

    /**
     * 星敏坐标系到J2000地心惯性协议坐标系转换（星敏四元数解算，标量在前）
     *
     * @param quaternion
     * @return
     */
    private BigDecimal[][] sensor2eci(BigDecimal[] quaternion) {
        BigDecimal[][] eci2sensorTrans = ArrayUtils.newArray(3, 3);
        BigDecimal q4 = quaternion[0], q1 = quaternion[1], q2 = quaternion[2], q3 = quaternion[3];
        eci2sensorTrans[0][0] = BigDecimalUtil.add(q1.multiply(q1), q2.multiply(q2).negate(), q3.multiply(q3).negate(), q4.multiply(q4));
        eci2sensorTrans[0][1] = BigDecimalUtil.multiply(b2, BigDecimalUtil.add(q1.multiply(q2), q3.multiply(q4)));
        eci2sensorTrans[0][2] = BigDecimalUtil.multiply(b2, BigDecimalUtil.add(q1.multiply(q3), q2.multiply(q4).negate()));
        eci2sensorTrans[1][0] = BigDecimalUtil.multiply(b2, BigDecimalUtil.add(q1.multiply(q2), q3.multiply(q4).negate()));
        eci2sensorTrans[1][1] = BigDecimalUtil.add(q1.multiply(q1).negate(), q2.multiply(q2), q3.multiply(q3).negate(), q4.multiply(q4));
        eci2sensorTrans[1][2] = BigDecimalUtil.multiply(b2, BigDecimalUtil.add(q2.multiply(q3), q1.multiply(q4)));
        eci2sensorTrans[2][0] = BigDecimalUtil.multiply(b2, BigDecimalUtil.add(q1.multiply(q3), q2.multiply(q4)));
        eci2sensorTrans[2][1] = BigDecimalUtil.multiply(b2, BigDecimalUtil.add(q2.multiply(q3), q1.multiply(q4).negate()));
        eci2sensorTrans[2][2] = BigDecimalUtil.add(q1.multiply(q1).negate(), q2.multiply(q2).negate(), q3.multiply(q3), q4.multiply(q4));
        return ArrayUtils.t(eci2sensorTrans);
    }

    /**
     * 生产海丝二号水色卫星遥感数据标准L1A级别有理函数模型文件
     *
     * @param gnssDataMap
     * @param sensorADataMap
     * @return
     */
    private List<BigDecimal[]> productL1ARFM(Map<BigDecimal, GnssData> gnssDataMap, Map<BigDecimal, SensorData> sensorDataMap, String savePath) {
        List<BigDecimal[]> lonLatList = calcPoints(gnssDataMap, sensorDataMap);
        normalize(lonLatList, savePath);
        return lonLatList;
    }


    private void productL1ARFM_NIR(List<BigDecimal[]> lonLatList, String savePath) {
        for (int i = 0; i < lonLatList.size(); i++) {
            BigDecimal[] value = lonLatList.get(0);
            value[0] = BigDecimalUtil.divide(value[0], b2);
            value[1] = BigDecimalUtil.divide(value[1], b2);
        }
        normalize(lonLatList, savePath);
    }


    private List<BigDecimal[]> calcPoints(Map<BigDecimal, GnssData> gnssDataMap, Map<BigDecimal, SensorData> sensorDataMap) {
        int pixel_width = 158;
        List<CameraData> cameraDataList = getAssistCacheDataFirst().getCameraDataList();
        int cameradataSize = 5056 / 158 + 1;
        BigDecimal altitude = BigDecimal.ZERO;
        List<BigDecimal[]> ret = new ArrayList<BigDecimal[]>(cameradataSize * cameradataSize);
        for (int index = 0; index < cameradataSize; index++) {
            CameraData cameraData = cameraDataList.get(index * pixel_width + CALC_LINE);
            BigDecimal utcTime = cameraData.getImageTime();
            BigDecimal[] position = calcGNSS(utcTime, gnssDataMap);
            BigDecimal[] quaternion = calcSphere(utcTime, sensorDataMap);
            for (int sIndex = 0; sIndex < cameradataSize; sIndex++) {
                int line = sIndex * pixel_width + 1;
                if (line > cameradataSize) {
                    line = cameradataSize - 1;
                }
                BigDecimal[] auatArray = calcQuaternion(cameraData, utcTime, position, quaternion, altitude, line);
                BigDecimal[] retArray = {BigDecimal.valueOf(line), BigDecimal.valueOf(index + 1), auatArray[1], auatArray[0], auatArray[2]};
                ret.add(retArray);
            }
        }
        return ret;
    }

    /**
     * 归一化地理经纬度信息
     *
     * @param lonLatList
     * @param savePath
     */
    private void normalize(List<BigDecimal[]> lonLatList, String savePath) {
        BigDecimal[] array0 = ArrayUtils.splitListSort(lonLatList, 0);
        BigDecimal sampleOff = BigDecimalUtil.divide(array0[0].add(array0[array0.length - 1]), b2);
        BigDecimal sampleScale = BigDecimalUtil.divide(array0[array0.length - 1].subtract(array0[0]), b2);

        BigDecimal[] array1 = ArrayUtils.splitListSort(lonLatList, 1);
        BigDecimal lineOff = BigDecimalUtil.divide(array1[0].add(array1[array1.length - 1]), b2);
        BigDecimal lineScale = BigDecimalUtil.divide(array1[array1.length - 1].subtract(array1[0]), b2);

        BigDecimal[] array2 = ArrayUtils.splitListSort(lonLatList, 2);
        BigDecimal lonOff = BigDecimalUtil.divide(array2[0].add(array2[array2.length - 1]), b2);
        BigDecimal lonScale = BigDecimalUtil.divide(array2[array2.length - 1].subtract(array2[0]), b2);

        BigDecimal[] array3 = ArrayUtils.splitListSort(lonLatList, 3);
        BigDecimal latOff = BigDecimalUtil.divide(array3[0].add(array3[array3.length - 1]), b2);
        BigDecimal latScale = BigDecimalUtil.divide(array3[array3.length - 1].subtract(array3[0]), b2);

        BigDecimal[] array4 = ArrayUtils.splitListSort(lonLatList, 4);
        BigDecimal heiOff = BigDecimalUtil.divide(array4[0].add(array4[array4.length - 1]), b2);
        BigDecimal heiScale = BigDecimalUtil.divide(array4[array4.length - 1].subtract(array4[0]), b2);

        BigDecimal[] vecOff = {sampleOff, lineOff, lonOff, latOff, heiOff};
        BigDecimal[] vecScale = {sampleScale, lineScale, lonScale, latScale, heiScale};
        BigDecimal[][] lonLatArray = lonLatList.toArray(new BigDecimal[lonLatList.size()][lonLatList.get(0).length]);
        BigDecimal[][] lonLatNormArr = ArrayUtils.div(ArrayUtils.subtract(lonLatArray, vecOff), vecScale);

        MatrixRetVo r0 = calcMatrix(lonLatNormArr, 0);
        MatrixRetVo r1 = calcMatrix(lonLatNormArr, 1);

        BigDecimal[] r0d = PythonHttpUtil.ridgeRegres(r0.getRet(), r0.getRet2());
        BigDecimal[] r1d = PythonHttpUtil.ridgeRegres(r1.getRet(), r1.getRet2());

        writeRPC(vecOff, vecScale, r0d, r1d, savePath);
    }

    private void writeRPC(BigDecimal[] vecOff, BigDecimal[] vecScale, BigDecimal[] Xs, BigDecimal[] Xl, String savePath) {
        StringBuffer textContent = new StringBuffer();
        BigDecimal sampleOff = vecOff[0], lineOff = vecOff[1], lonOff = vecOff[2], latOff = vecOff[3], heiOff = vecOff[4];
        BigDecimal sampleScale = vecScale[0], lineScale = vecScale[1], lonScale = vecScale[2], latScale = vecScale[3], heiScale = vecScale[4];

        textContent.append("LINE_OFF: ").append(String.format("%.2f", lineOff)).append(" pixels \n")
                .append("SAMP_OFF: ").append(String.format("%.2f", sampleOff)).append(" pixels \n")
                .append("LAT_OFF: ").append(String.format("%.8f", latOff)).append(" degrees \n")
                .append("LONG_OFF: ").append(String.format("%.8f", lonOff)).append(" degrees \n")
                .append("HEIGHT_OFF: ").append(String.format("%.3f", heiOff)).append(" meters \n")
                .append("LINE_SCALE: ").append(String.format("%.2f", lineScale)).append(" pixels \n")
                .append("SAMP_SCALE: ").append(String.format("%.2f", sampleScale)).append(" pixels \n")
                .append("LAT_SCALE: ").append(String.format("%.8f", BigDecimalUtil.divide(latScale, b2))).append(" degrees \n")
                .append("LONG_SCALE: ").append(String.format("%.8f", lonScale)).append(" degrees \n")
                .append("HEIGHT_SCALE: ").append(String.format("%.8f", heiScale)).append(" meters \n");
        for (int i = 0; i < 20; i++) {
            textContent.append("LINE_NUM_COEFF_" + (i + 1) + ":").append(String.format("%.15f", Xl[i])).append("\n");
        }
        textContent.append("LINE_DEN_COEFF_1:    +1.000000000000000e+00\n");

        for (int i = 0; i < 19; i++) {
            textContent.append("LINE_NUM_COEFF_" + (i + 2) + ":").append(String.format("%.15f", Xl[i + 20])).append("\n");
        }
        for (int i = 0; i < 20; i++) {
            textContent.append("SAMP_NUM_COEFF_" + (i + 1) + ":").append(String.format("%.15f", Xs[i])).append("\n");
        }
        textContent.append("SAMP_DEN_COEFF_1:    +1.000000000000000e+00\n");
        for (int i = 0; i < 19; i++) {
            textContent.append("SAMP_NUM_COEFF_" + (i + 2) + ":").append(String.format("%.15f", Xs[i + 20])).append("\n");
        }
        FileUtil.writeString(textContent.toString(), savePath, CharsetUtil.UTF_8);
    }


    private MatrixRetVo calcMatrix(BigDecimal[][] lonLatNormArr, int pos) {
        List<BigDecimal[]> ret = new ArrayList<BigDecimal[]>(lonLatNormArr.length);
        List<BigDecimal> ret2 = new ArrayList<BigDecimal>(lonLatNormArr.length);
        int length = lonLatNormArr.length;
        for (int i = 0; i < length; i++) {
            BigDecimal[] lonlatArray = lonLatNormArr[i];
            BigDecimal val = lonlatArray[pos];
            BigDecimal V = lonlatArray[2];
            BigDecimal U = lonlatArray[3];
            BigDecimal W = lonlatArray[4];
            ret.add(calcVec(val, V, U, W));
            ret2.add(val);
        }
        return new MatrixRetVo(ret, ret2);
    }

    private BigDecimal[] calcVec(BigDecimal val, BigDecimal V, BigDecimal U, BigDecimal W) {
        BigDecimal[] vec1 = {
                BigDecimal.ONE, V, U, W, V.multiply(U), V.multiply(W), U.multiply(W),
                BigDecimalUtil.pow(V, 2), BigDecimalUtil.pow(U, 2), BigDecimalUtil.pow(W, 2),
                BigDecimalUtil.multiply(V, U, W), BigDecimalUtil.pow(V, 3),
                BigDecimalUtil.multiply(V, BigDecimalUtil.pow(U, 2)),
                BigDecimalUtil.multiply(V, BigDecimalUtil.pow(W, 2)),
                BigDecimalUtil.multiply(BigDecimalUtil.pow(V, 2), U),
                BigDecimalUtil.pow(U, 3),
                BigDecimalUtil.multiply(U, BigDecimalUtil.pow(W, 2)),
                BigDecimalUtil.multiply(BigDecimalUtil.pow(V, 2), W),
                BigDecimalUtil.multiply(BigDecimalUtil.pow(U, 2), U),
                BigDecimalUtil.pow(W, 3)
        };
        BigDecimal[] vec2 = ArrayUtils.sub(vec1, 0, vec1.length);
        vec2 = ArrayUtils.mul(vec2, val.negate());
        return ArrayUtils.addAll(vec1, vec2);
    }


    /**
     * J2000地心惯性协议坐标系到WGS84地心直角坐标系转换
     *
     * @param utcTimestamp
     * @return
     */
    private BigDecimal[][] eci2ecef(BigDecimal utcTimestamp) {
        return PythonHttpUtil.eci2ecef(utcTimestamp);
    }

    /**
     * WGS84地心直角坐标系到WGS84地理坐标系转换
     *
     * @param utcTimestamp
     * @return
     */
    private BigDecimal[] ecef2geodetic(BigDecimal[] ecefPosition) {
        return PythonHttpUtil.ecef2geodetic(ecefPosition[0], ecefPosition[1], ecefPosition[2]);
    }


    private BigDecimal[] equationSolver(BigDecimal altitude, BigDecimal[] attitude_vector, BigDecimal[] position) {
        BigDecimal[] target_vector = ArrayUtils.newArray(3);
        BigDecimal A = BigDecimalUtil.add(altitude, 6378137.0), B = BigDecimalUtil.add(altitude, 6356752.3);
        BigDecimal x = attitude_vector[0], y = attitude_vector[1], z = attitude_vector[2],
                X = position[0], Y = position[1], Z = position[2];
        BigDecimal a =
                BigDecimalUtil.divide(BigDecimalUtil.pow(x, 2).add(BigDecimalUtil.pow(y, 2)), BigDecimalUtil.pow(A, 2)).add(
                        BigDecimalUtil.divide(BigDecimalUtil.pow(z, 2), BigDecimalUtil.pow(B, 2)));
        BigDecimal b = BigDecimalUtil.divide(BigDecimalUtil.multiply(X, x).add(BigDecimalUtil.multiply(Y, y)).multiply(b2), BigDecimalUtil.pow(A, 2)).add(
                BigDecimalUtil.divide(BigDecimalUtil.multiply(b2, Z, z), BigDecimalUtil.pow(B, 2)));
        BigDecimal c = BigDecimalUtil.add(BigDecimalUtil.divide(BigDecimalUtil.add(BigDecimalUtil.pow(X, 2), BigDecimalUtil.pow(Y, 2)), BigDecimalUtil.pow(A, 2)), BigDecimalUtil.divide(BigDecimalUtil.pow(Z, 2), BigDecimalUtil.pow(B, 2)), BigDecimal.ONE.negate());
        BigDecimal temp = BigDecimalUtil.add(BigDecimalUtil.pow(b, 2), BigDecimalUtil.multiply(BigDecimal.valueOf(4), a, c).negate());
        if (BigDecimalUtil.le(temp, BigDecimal.ZERO))
            return target_vector;
        BigDecimal ans1 = BigDecimalUtil.divide(BigDecimalUtil.add(b.negate(), BigDecimalUtil.sqrt(temp).negate()), BigDecimalUtil.multiply(b2, a)),
                ans2 = BigDecimalUtil.divide(BigDecimalUtil.add(b.negate(), BigDecimalUtil.sqrt(temp)), BigDecimalUtil.multiply(b2, a));
        BigDecimal ans = BigDecimalUtil.le(ans1, ans2) ? ans1 : ans2;
        return ArrayUtils.add(ArrayUtils.mul(attitude_vector, ans), position);
    }

    /**
     * 瞬时轨道坐标系到J2000地心惯性协议坐标系转换（卫星的位置和速度信息）
     *
     * @param position
     * @param velocity
     * @return
     */
    public BigDecimal[][] orbital2eci(BigDecimal[] position, BigDecimal[] velocity) {
        BigDecimal radius = BigDecimalUtil.sqrt(ArrayUtils.sum(ArrayUtils.pow(position, 2)));
        BigDecimal velocity_scalar = BigDecimalUtil.sqrt(ArrayUtils.sum(ArrayUtils.pow(velocity, 2)));
        BigDecimal[] vector1 = ArrayUtils.div(velocity, velocity_scalar);
        BigDecimal[] vector2 = ArrayUtils.div(ArrayUtils.cross(velocity, position), (radius.multiply(velocity_scalar)));
        BigDecimal[] vector3 = ArrayUtils.cross(vector1, vector2);
        BigDecimal[][] orbital2eci_trans = ArrayUtils.stack(vector1, vector2, vector3);
        return ArrayUtils.t(orbital2eci_trans);
    }


    /**
     * 卫星本体坐标系到瞬时轨道坐标系转换（陀螺仪姿态欧拉角）
     *
     * @param euler_radians
     * @return
     */
    public BigDecimal[][] body2orbital(BigDecimal[] euler_radians) {
        euler_radians = ArrayUtils.div(ArrayUtils.mul(euler_radians, BigDecimal.valueOf(Math.PI)), BigDecimal.valueOf(180.0));
        BigDecimal roll = euler_radians[0], pitch = euler_radians[1], yaw = euler_radians[2];
        BigDecimal[][] gyro2orbital_trans = ArrayUtils.newArray(3, 3);
        gyro2orbital_trans[0][0] = BigDecimalUtil.multiply(BigDecimalUtil.cos(pitch), BigDecimalUtil.cos(yaw)).add(BigDecimalUtil.multiply(BigDecimalUtil.sin(yaw), BigDecimalUtil.sin(pitch), BigDecimalUtil.sin(roll)).negate());

        gyro2orbital_trans[0][1] = BigDecimalUtil.multiply(BigDecimalUtil.cos(pitch), BigDecimalUtil.cos(yaw)).add(BigDecimalUtil.multiply(BigDecimalUtil.sin(yaw), BigDecimalUtil.sin(pitch), BigDecimalUtil.sin(roll)));
        gyro2orbital_trans[0][2] = BigDecimalUtil.multiply(BigDecimalUtil.cos(roll), BigDecimalUtil.sin(pitch)).negate();
        gyro2orbital_trans[1][0] = BigDecimalUtil.multiply(BigDecimalUtil.cos(roll), BigDecimalUtil.sin(yaw)).negate();
        gyro2orbital_trans[1][1] = BigDecimalUtil.multiply(BigDecimalUtil.cos(roll), BigDecimalUtil.cos(yaw));
        gyro2orbital_trans[1][2] = BigDecimalUtil.sin(roll);

        gyro2orbital_trans[2][0] = BigDecimalUtil.multiply(BigDecimalUtil.sin(pitch), BigDecimalUtil.cos(yaw)).add(BigDecimalUtil.multiply(BigDecimalUtil.sin(roll), BigDecimalUtil.cos(pitch), BigDecimalUtil.sin(yaw)));
        gyro2orbital_trans[2][1] = BigDecimalUtil.multiply(BigDecimalUtil.sin(pitch), BigDecimalUtil.cos(yaw)).add(BigDecimalUtil.multiply(BigDecimalUtil.sin(roll), BigDecimalUtil.cos(pitch), BigDecimalUtil.sin(yaw)).negate());
        gyro2orbital_trans[2][2] = BigDecimalUtil.multiply(BigDecimalUtil.cos(roll), BigDecimalUtil.cos(pitch));
        BigDecimal body2gyro_trans[][] = ArrayUtils.t(gyro2orbital_trans);
        return ArrayUtils.dot(body2gyro_trans, gyro2orbital_trans);
    }


    /**
     * # 相机坐标系下图像像素的位置信息
     *
     * @return
     */
    private BigDecimal[] imageLocate(int line) {
        line = line + 1;
        BigDecimal b1000 = BigDecimal.valueOf(1000);
        BigDecimal x = BigDecimal.valueOf(0.863956);
        BigDecimal y = BigDecimal.valueOf(2528.5).subtract(BigDecimal.valueOf(line)).multiply(BigDecimal.valueOf(0.004250));
        BigDecimal[] pixelLocation = ArrayUtils.newArray(3);
        pixelLocation[0] = x.divide(b1000);
        pixelLocation[1] = y.divide(b1000);
        pixelLocation[2] = BigDecimal.valueOf(110).divide(b1000);
        ;
        return pixelLocation;
    }

    /**
     * 获取成像时间戳的最近星敏时间戳
     *
     * @param timestamp
     * @param dataMap
     * @return
     */
    private BigDecimal[] calcNeigh(BigDecimal timestamp, Map<BigDecimal, SensorData> dataMap) {
        BigDecimal[] ret = ArrayUtils.newArray(2);
        BigDecimal[] arr = dataMap.keySet().stream().map(s -> s).toArray(BigDecimal[]::new);
        Arrays.sort(arr);
        int index = ArrayUtils.binaryLikeSearch(arr, 0, arr.length - 1, timestamp);
        index = (index == 0) ? 1 : index;
        try {
            ret[0] = arr[index - 1];
            ret[1] = arr[index];
        } catch (Exception e) {
            ret[0] = arr[0];
            ret[1] = arr[0];
        }
        log.info("{} calcNeigh \b==>>src {} \n calc=> {}", timestamp, JacksonUtil.toJsonString(arr), index);
        return ret;
    }


    private BigDecimal[] generateTiffXml(BandDataInfo bandDataInfo) throws Exception {
        AssistXmlData data = new AssistXmlData();
        data.initXmu();
        data.setSatellite(getSatellite().getEnName());
        data.setTaskID(fileInfo.getTaskId());
        data.setXmlName(bandDataInfo.getTiffInfo().getSubFolder().concat(".xml"));
        data.setReceiveStation(stationName);
        data.setFrameIndexofTask(String.valueOf(bandDataInfo.getImageCount()));
        data.setImageName(bandDataInfo.getTiffInfo().getSubFolder());
        data.setProductID(data.getSatellite());

        Integer centerIndex = bandDataInfo.getTiffInfo().getHeight() / 2 + CALC_LINE;
        CameraData centerCam = getAssistCacheDataFirst().getCameraDataList().get(centerIndex);
        LocalDateTime imageTime = DateUtil.toLocalDateTime(centerCam.getUtcTime().longValue() * 1000);
//        imageTime.plusHours(8);
        data.setProduceTime(imageTime.toString());
        data.setImagingTime(data.getProduceTime());
        GnssData centerGnss = getAssistCacheDataFirst().getGnssDataList().get(centerIndex / 12);
        data.setSatelliteX(centerGnss.getSatelliteX().toString());
        data.setSatelliteY(centerGnss.getSatelliteY().toString());
        data.setSatelliteZ(centerGnss.getSatelliteZ().toString());
        data.setSatelliteVelX(centerGnss.getSatelliteVelX().toString());
        data.setSatelliteVelY(centerGnss.getSatelliteVelY().toString());
        data.setSatelliteVelZ(centerGnss.getSatelliteVelZ().toString());

        BigDecimal[] satEcefInfo = PythonHttpUtil.ecef2geodetic(centerGnss.getSatelliteX(), centerGnss.getSatelliteY(), centerGnss.getSatelliteZ());
        data.setSatelliteLat(satEcefInfo[0].toString());
        data.setSatelliteLon(satEcefInfo[1].toString());
        data.setSatelliteAlt(satEcefInfo[2].toString());

        data.setSemimajorAxis(centerGnss.getSemimajor_axis());
        data.setEccentricity(centerGnss.getEccentricity());
        data.setInclination(centerGnss.getInclination());
        data.setRAAN(centerGnss.getAscending_node());
        data.setArgumentofPeriapsis(centerGnss.getArgument_perigee());
        data.setMeanAnomaly(centerGnss.getMean_anomaly());

        AttitudeData centerAtt = getAssistCacheDataFirst().getAttitudeDataList().get(centerIndex / 3);
        data.setRoll(centerAtt.getRoll());
        data.setPitch(centerAtt.getPitch());
        data.setYaw(centerAtt.getYaw());
        SensorData centerSensor = null;
        Map<BigDecimal, SensorData> sensorDataMap = null;
        if (isCameraA) {
            centerSensor = getAssistCacheDataFirst().getSensorADataList().get(centerIndex / 3);
            data.setStarSensor("A");
            sensorDataMap = getAssistCacheDataFirst().getSensorADataList().stream()
                    .collect(Collectors.toMap(SensorAData::getImageTime, Function.identity(), (key1, key2) -> key2));
        } else {
            centerSensor = getAssistCacheDataFirst().getSensorBDataList().get(centerIndex / 3);
            data.setStarSensor("B");
            sensorDataMap = getAssistCacheDataFirst().getSensorBDataList().stream()
                    .collect(Collectors.toMap(SensorBData::getImageTime, Function.identity(), (key1, key2) -> key2));

        }
        data.setQ4(centerSensor.getSensor_q4().toString());
        data.setQ1(centerSensor.getSensor_q1().toString());
        data.setQ2(centerSensor.getSensor_q2().toString());
        data.setQ3(centerSensor.getSensor_q3().toString());

        Map<BigDecimal, GnssData> gnssDataMap = getAssistCacheDataFirst().getGnssDataList().stream()
                .collect(Collectors.toMap(GnssData::getImageTime, Function.identity(), (key1, key2) -> key2));

        BigDecimal[] latLonList = calcCorners(gnssDataMap, sensorDataMap);
//        latUL, lonUL, latUR, lonUR, latLR, lonLR, latLL, lonLL, latCenter, lonCenter = latLonList
        data.setUpperLeftLatitude(latLonList[0].toString());
        data.setUpperLeftLongitude(latLonList[1].toString());
        data.setUpperRightLatitude(latLonList[2].toString());
        data.setUpperRightLongitude(latLonList[3].toString());
        data.setLowerRightLatitude(latLonList[4].toString());
        data.setLowerRightLongitude(latLonList[5].toString());
        data.setLowerLeftLatitude(latLonList[6].toString());
        data.setLowerLeftLongitude(latLonList[7].toString());

        data.setCenterLatitude(latLonList[8].toString());
        data.setCenterLongitude(latLonList[9].toString());

        if (showUnMergeImg) {
            double[] calcRet = PythonHttpUtil.calcTransform(latLonList, bandDataInfo.getTiffInfo().getWidth());
            for (Integer bandKey : getBandDataMapFirst().keySet()) {
                setTransForm(getBandDataMapFirst().get(bandKey), calcRet);
            }
            generateRGbQuickView(bandDataInfo.getTiffInfo().getTiffPath(), bandDataInfo.getTiffInfo().getEmptyPath());
        }

        BigDecimal[] satInfo = {centerGnss.getSatelliteX(), centerGnss.getSatelliteY(), centerGnss.getSatelliteZ()};
        Map<String, BigDecimal> satMap = PythonHttpUtil.calcSolarInfo(imageTime.toInstant(ZoneOffset.ofHours(8)).toEpochMilli() / 1000, latLonList[9], latLonList[8], satInfo);
        data.setSolarAzimuth(String.valueOf(satMap.get("solarAzimuth")));
        data.setSolarElevation(String.valueOf(satMap.get("solarElevation")));
        data.setSatelliteAzimuth(String.valueOf(satMap.get("satelliteAzimuth")));
        data.setSatelliteElevation(String.valueOf(satMap.get("satelliteElevation")));

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder db = factory.newDocumentBuilder();
        Document document = db.newDocument();
        // 不显示standalone="no"
        document.setXmlStandalone(true);
        Element metadata = document.createElement("metadata");
        Field[] fields = data.getClass().getDeclaredFields();
        for (Field field : fields) {
            if (null == field.getAnnotation(Transient.class)) {
                field.setAccessible(true);
                Element name = document.createElement(field.getName());
                name.setTextContent("" + field.get(data));
                metadata.appendChild(name);
            }
        }
        // 将bookstore节点（已包含book）添加到dom树中
        document.appendChild(metadata);
        // 创建TransformerFactory对象
        TransformerFactory tff = TransformerFactory.newInstance();
        // 创建 Transformer对象
        Transformer tf = tff.newTransformer();
        // 输出内容是否使用换行
        tf.setOutputProperty(OutputKeys.INDENT, "yes");
        // 创建xml文件并写入内容
        log.info("写入xml文件{}", data.getXmlName());
        tf.transform(new DOMSource(document), new StreamResult(new File(bandDataInfo.getTiffInfo().getPath().concat(data.getXmlName()))));
        if (!onlyXml) {
//          List<BigDecimal[]> rfmLatLonList =  productL1ARFM(gnssDataMap, sensorADataMap, bandDataInfo.getTiffInfo().getEmptyPath()+"_rpc1.txt");
//          productL1ARFM_NIR(rfmLatLonList, bandDataInfo.getTiffInfo().getEmptyPath()+"_rpc2.txt");
        }
        ShapeFileWriterUtils.writePointData(bandDataInfo.getTiffInfo().getPath().concat(data.getXmlName().replaceAll(".xml", ".shp")),
                Polygon.class,
                // Polygon信息
                Double.valueOf(data.getUpperLeftLongitude()), Double.valueOf(data.getUpperLeftLatitude()),
                Double.valueOf(data.getUpperRightLongitude()), Double.valueOf(data.getUpperRightLatitude()),
                Double.valueOf(data.getLowerRightLongitude()), Double.valueOf(data.getLowerRightLatitude()),
                Double.valueOf(data.getLowerLeftLongitude()), Double.valueOf(data.getLowerLeftLatitude()),
                Double.valueOf(data.getUpperLeftLongitude()), Double.valueOf(data.getUpperLeftLatitude()));
        String absolutePath = bandDataInfo.getTiffInfo().getPath();
        if (StringUtils.isNotBlank(fileInfo.getDownloadPath())) {
            absolutePath = bandDataInfo.getTiffInfo().getPath().replace(new File(fileInfo.getDownloadPath()).getParent(), StringUtils.EMPTY);
        }
        asyncSendOrderly(new ReleaseGeoInfo(getSatellite().getId(), bandDataInfo.getTiffInfo().getPath(), bandDataInfo.getTiffInfo().getTiffName(), absolutePath));
        return latLonList;
    }

    public void asyncSendOrderly(ReleaseGeoInfo ety) {
        ServiceUtil.instance.rocketMQService.asyncSendOrderly(RocketMQGlobalConstant.TOPIC_RELEASE_GEO_MSG, ety);
    }

    /**
     * 获得地理投影坐标系
     *
     * @return
     */
    private String getProjection() {
        String projection = "GEOGCS[\"WGS 84\",DATUM[\"WGS_1984\",SPHEROID[\"WGS 84\",6378137,298.257223563,AUTHORITY[\"EPSG\",\"7030\"]],AUTHORITY[\"EPSG\",\"6326\"]],PRIMEM[\"Greenwich\",0,AUTHORITY[\"EPSG\",\"8901\"]],UNIT[\"degree\",0.0174532925199433,AUTHORITY[\"EPSG\",\"9122\"]],AXIS[\"Latitude\",NORTH],AXIS[\"Longitude\",EAST],AUTHORITY[\"EPSG\",\"4326\"]]";
        return projection;
    }

    public void writeTiff(String path, BigDecimal[] latLonList, double[][]... imgOut) {
        log.info("写入文件{}", path);
        int h = imgOut[0].length, w = imgOut[0][0].length, bands = imgOut.length;
        Dataset dataset = oDriver.Create(path, w, h, bands, gdalconst.GDT_Int16);
        dataset.SetProjection(getProjection());
        double[] calcRet = PythonHttpUtil.calcTransform(latLonList, w);
        dataset.SetGeoTransform(calcRet);
        for (int bandType = 0; bandType < bands; bandType++) {
            Band band = dataset.GetRasterBand(bandType + 1);// 波段 (色彩)
            for (int index = 0; index < h; index++) {
                band.WriteRaster(0, index, w, 1, imgOut[bandType][index]);
            }
        }
        dataset.delete();
    }

    public void writeTiff(String path, BigDecimal[] latLonList, int maxBands, int bandIndex, double[][] imgOut) {
        log.info("写入文件{}", path);
        int h = imgOut.length, w = imgOut[0].length;
        Dataset dataset = gdal.Open(path, gdalconst.GA_Update);
        if (ObjectUtil.isEmpty(dataset)) {
            dataset = oDriver.Create(path, w, h, maxBands, gdalconst.GA_Update);
            dataset.SetProjection(getProjection());
            double[] calcRet = PythonHttpUtil.calcTransform(latLonList, w);
            dataset.SetGeoTransform(calcRet);
        }
        Band band = dataset.GetRasterBand(bandIndex);// 波段 (色彩)
        for (int index = 0; index < h; index++) {
            band.WriteRaster(0, index, w, 1, imgOut[index]);
        }
        dataset.delete();
    }

    public void setTransForm(BandDataInfo bandDataInfo, double[] calcRet) {
        if (calcRet[1] != 0.00
                && calcRet[4] != 0.00) {
            Dataset dataset = gdal.Open(bandDataInfo.getTiffInfo().getTiffPath(), gdalconst.GA_Update);
            dataset.SetGeoTransform(calcRet);
            try {
                // 单波段设置nodata
                dataset.GetRasterBand(1).SetNoDataValue(0.00);
            } catch (Exception e) {
                log.error("nodata set error", e);
            }
            dataset.delete();
        }
    }

    private void handlerAssistData(String hexData) {
        String cameraAssistData = StrUtil.subWithLength(hexData, 0, 100), satAssData = StrUtil.subWithLength(hexData, 100, 88);
        CameraData cameraData = generateCameraFile(cameraAssistData);
        if (!isStartHandler) {
            return;
        }
        satAssistBuffer.append(satAssData);
        /*辅助数据完整，开始处理*/
        if (satAssistBuffer.length() == ASSIST_DAT_COMPLENT_LENGTH) {
            boolean isLeft = "0B".equals(cameraData.getWork_mode());
            /* 处理辅助数据信息,并标记当前的谱段的拍摄时间*/
            handlerSatelliteAssistData(isLeft);
        }
    }


    private void removeUnCompleteTiff() {
        for (Integer ingKey : bandDataMap.keySet()) {
            Map<Integer, BandDataInfo> cacheInfoMap = bandDataMap.get(ingKey);
            boolean isComplete = isCompleteAll(cacheInfoMap);
            for (Integer bandKey : cacheInfoMap.keySet()) {
                BandDataInfo cacheBand = cacheInfoMap.get(bandKey);
                if (null != cacheBand) {
                    cacheBand.clearDataset();
                }
            }
            BandTiffInfo cacheTiffInfo = cacheInfoMap.get(BAND5).getTiffInfo();
            if (!isComplete && null != cacheTiffInfo && StringUtils.isNotBlank(cacheTiffInfo.getSubFolder())) {
                FileUtil.del(cacheTiffInfo.getPath());
            }
        }
    }

    private void resetBandData() {
        removeUnCompleteTiff();
        bandDataMap.clear();
        bandDataMap.put(BAND1, new HashMap<>());
        for (Integer band : bandArray) {
            BandDataInfo bandDataInfo = new BandDataInfo(band);
//            bandDataInfo.setShowImg(showDebugImg);
            bandDataInfo.setStartRow(cameraStartRowMap.get(isCameraA).get(band));
            BandTiffInfo bandTiffInfo = band > BAND6 ? new BandTiffInfo(imageConfig.getSWidth(), imageConfig.getSHeight(), imageConfig.getSRepeatHeight()) : new BandTiffInfo(imageConfig.getWidth(), imageConfig.getHeight(), imageConfig.getRepeatHeight());
            bandDataInfo.setTiffInfo(bandTiffInfo);
            bandDataMap.get(BAND1).put(band, bandDataInfo);
        }
    }

    private void resetAssistCacheData() {
        assistCacheData = new AssistCacheData();
    }


    private void handlerSatelliteAssistData(boolean isLeft) {
        String hexData = satAssistBuffer.toString();
        generateAttitudeData(StrUtil.subWithLength(hexData, 70 * 2, 43 * 2)
                , StrUtil.subWithLength(hexData, 113 * 2, 43 * 2)
                , StrUtil.subWithLength(hexData, 156 * 2, 43 * 2)
                , StrUtil.subWithLength(hexData, 199 * 2, 43 * 2));
        generateGnssData(hexData);
        generateSensorData(StrUtil.subWithLength(hexData, 242 * 2, 47 * 2)
                , StrUtil.subWithLength(hexData, 289 * 2, 47 * 2)
                , StrUtil.subWithLength(hexData, 336 * 2, 47 * 2)
                , StrUtil.subWithLength(hexData, 383 * 2, 47 * 2));
    }


    private void generateGnssData(String hexData) {
        GnssData data = new GnssData();
        try {
            data.setCameraR_pushT(Long.valueOf(StrUtil.subWithLength(hexData, 7 * 2, 4 * 2), 16).toString());
            data.setCameraL_pushT(Long.valueOf(StrUtil.subWithLength(hexData, 11 * 2, 4 * 2), 16).toString());
            data.setUTC_total_second(Long.valueOf(StrUtil.subWithLength(hexData, 15 * 2, 4 * 2), 16).toString());
            data.setUTC_total_ms(Long.valueOf(StrUtil.subWithLength(hexData, 19 * 2, 2 * 2), 16).toString());
//            data.setCheckKey(data.getUTC_total_second().concat(data.getUTC_total_ms()));
            data.setSatelliteX(transToBigDecimal(StrUtil.subWithLength(hexData, 21 * 2, 4 * 2)));
            data.setSatelliteY(transToBigDecimal(StrUtil.subWithLength(hexData, 25 * 2, 4 * 2)));
            data.setSatelliteZ(transToBigDecimal(StrUtil.subWithLength(hexData, 29 * 2, 4 * 2)));
            data.setSatelliteVelX(transToBigDecimal(StrUtil.subWithLength(hexData, 33 * 2, 4 * 2)));
            data.setSatelliteVelY(transToBigDecimal(StrUtil.subWithLength(hexData, 37 * 2, 4 * 2)));
            data.setSatelliteVelZ(transToBigDecimal(StrUtil.subWithLength(hexData, 41 * 2, 4 * 2)));
            data.setSemimajor_axis(transToFloat(StrUtil.subWithLength(hexData, 45 * 2, 4 * 2)).toString());
            data.setEccentricity(transToFloat(StrUtil.subWithLength(hexData, 49 * 2, 4 * 2)).toString());
            data.setInclination(transToFloat(StrUtil.subWithLength(hexData, 53 * 2, 4 * 2)).toString());
            data.setAscending_node(transToFloat(StrUtil.subWithLength(hexData, 57 * 2, 4 * 2)).toString());
            data.setArgument_perigee(transToFloat(StrUtil.subWithLength(hexData, 61 * 2, 4 * 2)).toString());
            data.setMean_anomaly(transToFloat(StrUtil.subWithLength(hexData, 65 * 2, 4 * 2)).toString());
            data.setPosition_type(HexUtil.hex2Bin(StrUtil.subWithLength(hexData, 69 * 2, 1 * 2)));
            data.setImageR_longitude(transToFloat(StrUtil.subWithLength(hexData, 430 * 2, 4 * 2)).toString());
            data.setImageR_latitude(transToFloat(StrUtil.subWithLength(hexData, 434 * 2, 4 * 2)).toString());
            data.setImageL_longitude(transToFloat(StrUtil.subWithLength(hexData, 438 * 2, 4 * 2)).toString());
            data.setImageL_latitude(transToFloat(StrUtil.subWithLength(hexData, 442 * 2, 4 * 2)).toString());
        } catch (Exception e) {
            log.error("Exception generateGnssData :{}", hexData);
        }
        getAssistCacheDataLast().getGnssDataList().add(data);
    }

    private void generateAttitudeData(String... hexDatas) {
        for (String hexData : hexDatas) {
            AttitudeData data = new AttitudeData();
            try {
                data.setSatellite_second(Long.valueOf(StrUtil.subWithLength(hexData, 0 * 2, 4 * 2), 16).toString());
                data.setSatellite_ms(Long.valueOf(StrUtil.subWithLength(hexData, 4 * 2, 2 * 2), 16).toString());
                data.setAngularVelX(transToFloat(StrUtil.subWithLength(hexData, 6 * 2, 4 * 2)));
                data.setAngularVelY(transToFloat(StrUtil.subWithLength(hexData, 10 * 2, 4 * 2)));
                data.setAngularVelZ(transToFloat(StrUtil.subWithLength(hexData, 14 * 2, 4 * 2)));
                data.setRoll(transToFloat(StrUtil.subWithLength(hexData, 18 * 2, 4 * 2)));
                data.setPitch(transToFloat(StrUtil.subWithLength(hexData, 22 * 2, 4 * 2)));
                data.setYaw(transToFloat(StrUtil.subWithLength(hexData, 26 * 2, 4 * 2)));
                data.setRollVel(transToFloat(StrUtil.subWithLength(hexData, 30 * 2, 4 * 2)));
                data.setPitchVel(transToFloat(StrUtil.subWithLength(hexData, 34 * 2, 4 * 2)));
                data.setYawVel(transToFloat(StrUtil.subWithLength(hexData, 38 * 2, 4 * 2)));
                data.setAttitude_mode(HexUtil.hex2Bin(StrUtil.subWithLength(hexData, 42 * 2, 1 * 2)));
            } catch (Exception e) {
                log.error(e.getMessage(), e);
            }
            getAssistCacheDataLast().getAttitudeDataList().add(data);
        }
    }

    private String transToFloat(String hexVal) {
        try {
            Long l = Long.parseLong(hexVal, 16);
            /* 若值中有科学计数e */
            BigDecimal bigDecimal = BigDecimal.valueOf(Float.intBitsToFloat(l.intValue()));
            return bigDecimal.setScale(6, BigDecimal.ROUND_HALF_DOWN).toString();
        } catch (Exception e) {
            log.info(hexVal, e);
            return "1.0";
        }
    }

    public BigDecimal transToBigDecimal(String hexVal) {
        try {
            Long l = Long.parseLong(hexVal, 16);
            /* 若值中有科学计数e */
            BigDecimal bigDecimal = BigDecimal.valueOf(Float.intBitsToFloat(l.intValue()));
            return bigDecimal.setScale(6, BigDecimal.ROUND_HALF_DOWN);
        } catch (Exception e) {
            log.info(hexVal, e);
            return new BigDecimal(1);
        }
    }

    private BigDecimal transBitInt(String hex) {
        return BigDecimal.valueOf(new BigInteger(hex, 16).intValue());
    }


    private void generateSensorData(String... hexDatas) {
        for (String hexData : hexDatas) {
            String effectiveness = Integer.toBinaryString(HexUtil.hexToBytes(StrUtil.subWithLength(hexData, 46 * 2, 1 * 2))[0] & 0x03);
            SensorAData dataA = new SensorAData();
            dataA.setSensor_second(Long.valueOf(StrUtil.subWithLength(hexData, 0 * 2, 4 * 2), 16).toString());
            double sensor_ms = NumberUtil.mul(Long.valueOf(StrUtil.subWithLength(hexData, 4 * 2, 1 * 2), 16) * 65535 + Long.valueOf(StrUtil.subWithLength(hexData, 5 * 2, 2 * 2), 16), 0.04096);
            dataA.setSensor_ms((int) sensor_ms);
            dataA.setSensor_q4(BigDecimalUtil.divide(transBitInt(StrUtil.subWithLength(hexData, 7 * 2, 4 * 2)), 2147483647));
            dataA.setSensor_q1(BigDecimalUtil.divide(transBitInt(StrUtil.subWithLength(hexData, 11 * 2, 4 * 2)), 2147483647));
            dataA.setSensor_q2(BigDecimalUtil.divide(transBitInt(StrUtil.subWithLength(hexData, 15 * 2, 4 * 2)), 2147483647));
            dataA.setSensor_q3(BigDecimalUtil.divide(transBitInt(StrUtil.subWithLength(hexData, 19 * 2, 4 * 2)), 2147483647));
            dataA.setSensor_effect(effectiveness.substring(0, 1));
            getAssistCacheDataLast().getSensorADataList().add(dataA);

            SensorBData dataB = new SensorBData();
            dataB.setSensor_second(Long.valueOf(StrUtil.subWithLength(hexData, 23 * 2, 4 * 2), 16).toString());
            double sensorb_ms = NumberUtil.mul(Long.valueOf(StrUtil.subWithLength(hexData, 27 * 2, 1 * 2), 16) * 65535 + Long.valueOf(StrUtil.subWithLength(hexData, 28 * 2, 2 * 2), 16), 0.04096);
            dataB.setSensor_ms((int) sensorb_ms);
            dataB.setSensor_q4(BigDecimalUtil.divide(transBitInt(StrUtil.subWithLength(hexData, 30 * 2, 4 * 2)), 2147483647));
            dataB.setSensor_q1(BigDecimalUtil.divide(transBitInt(StrUtil.subWithLength(hexData, 34 * 2, 4 * 2)), 2147483647));
            dataB.setSensor_q2(BigDecimalUtil.divide(transBitInt(StrUtil.subWithLength(hexData, 38 * 2, 4 * 2)), 2147483647));
            dataB.setSensor_q3(BigDecimalUtil.divide(transBitInt(StrUtil.subWithLength(hexData, 42 * 2, 4 * 2)), 2147483647));
            dataB.setSensor_effect(effectiveness.substring(1));
            getAssistCacheDataLast().getSensorBDataList().add(dataB);
        }
    }

    private CameraData generateCameraFile(String cameraData) {
        CameraData data = generateCameraAssistData(cameraData);
        data.calcImageTime();
        BandDataInfo band5Info = getBandDataMapFirst().get(BAND5);
        if (StringUtils.isNotEmpty(band5Info.getTiffInfo().getFolder()) &&
                !data.getFolder(curTime).equals(band5Info.getTiffInfo().getFolder())) {
            isStartHandler = false;
            // 最后一个不完整，需要移除
            removeUnCompleteTiff();
        }
        //        log.info("getPackageID ==>> {}",data.getPackageID());
        if (!isStartHandler) {
            /* 首次启动拿到的包ID可能不为1，直接丢掉*/
            if (!Integer.valueOf(data.getPackageID()).equals(1)) {
                return null;
            }
            isStartHandler = true;
            /*丢弃废数据*/
            resetBandData();
            resetAssistCacheData();
            curTime = data.getGNSS_timestamp();
            satAssistBuffer.delete(0, satAssistBuffer.length());
            CALC_LINE = cameraStartRowMap.get(isCameraA).get(BAND2);
        }
        getAssistCacheDataLast().getCameraDataList().add(data);
        return data;
    }


    /**
     * 参见 表3-4 相机辅助数据
     *
     * @param cameraData 辅助数据
     * @return
     */
    private CameraData generateCameraAssistData(String cameraData) {
        CameraData data = new CameraData();
        data.setPackageID(Integer.valueOf(StrUtil.subWithLength(cameraData, 3 * 2, 1 * 2), 16).toString());
        data.setCameraID(StrUtil.subWithLength(cameraData, 4 * 2, 1 * 2).toUpperCase());
        data.setWork_mode(StrUtil.subWithLength(cameraData, 5 * 2, 1 * 2).concat("H"));
        data.setCount_20m(Integer.valueOf(StrUtil.subWithLength(cameraData, 6 * 2, 3 * 2), 16).toString());
        data.setCount_40m(Integer.valueOf(StrUtil.subWithLength(cameraData, 9 * 2, 3 * 2), 16).toString());
        data.setB01_exposure_level(Long.valueOf(StrUtil.subWithLength(cameraData, 12 * 2, 1 * 2), 16).toString());
        data.setB02_exposure_level(Long.valueOf(StrUtil.subWithLength(cameraData, 13 * 2, 1 * 2), 16).toString());
        data.setB03_exposure_level(Long.valueOf(StrUtil.subWithLength(cameraData, 14 * 2, 1 * 2), 16).toString());
        data.setB04_exposure_level(Long.valueOf(StrUtil.subWithLength(cameraData, 15 * 2, 1 * 2), 16).toString());
        data.setB05_exposure_level(Long.valueOf(StrUtil.subWithLength(cameraData, 16 * 2, 1 * 2), 16).toString());
        data.setB06_exposure_level(Long.valueOf(StrUtil.subWithLength(cameraData, 17 * 2, 1 * 2), 16).toString());
        data.setB07_exposure_level(Long.valueOf(StrUtil.subWithLength(cameraData, 18 * 2, 1 * 2), 16).toString());
        data.setB08_exposure_level(Long.valueOf(StrUtil.subWithLength(cameraData, 19 * 2, 1 * 2), 16).toString());
        data.setExposure_time(Integer.valueOf(StrUtil.subWithLength(cameraData, 20 * 2, 2 * 2), 16).toString());
        data.setAnalog_gain(Integer.valueOf(StrUtil.subWithLength(cameraData, 22 * 2, 1 * 2), 16).toString());
        data.setPulse_state(StrUtil.subWithLength(cameraData, 23 * 2, 1 * 2) + "H");
        String gnssTime = Long.valueOf(StrUtil.subWithLength(cameraData, 24 * 2, 4 * 2), 16) + "." + Long.valueOf(StrUtil.subWithLength(cameraData, 28 * 2, 2 * 2), 16);
        data.setGNSS_timestamp(BigDecimal.valueOf(Double.valueOf(gnssTime)));
        String onboardTime = Long.valueOf(StrUtil.subWithLength(cameraData, 30 * 2, 4 * 2), 16) + "." + Long.valueOf(StrUtil.subWithLength(cameraData, 34 * 2, 2 * 2), 16);
        data.setOnboard_timestamp(onboardTime);
        data.setPulse_count(Long.valueOf(StrUtil.subWithLength(cameraData, 36 * 2, 4 * 2), 16).toString());
        data.setLocal_count(Long.valueOf(StrUtil.subWithLength(cameraData, 40 * 2, 4 * 2), 16).toString());
        data.setOutput_mode(StrUtil.subWithLength(cameraData, 44 * 2, 1 * 2) + "H");
        data.setImage_mode(StrUtil.subWithLength(cameraData, 45 * 2, 1 * 2) + "H");
        data.setTransmission_mode(StrUtil.subWithLength(cameraData, 46 * 2, 1 * 2) + "H");
        /*剩余三个字节为保留字段，不解析*/
        return data;
    }

    public String transTextVal(String str, int length) {
        StringBuffer sb = new StringBuffer();
        try {
            int remain = length - str.length();// 计算所需补充空格长度
            if (remain == 0) {
                return str;
            }
            int midRemain = remain / 2;
            /*前补*/
            for (int index = 0; index < remain - midRemain; index++) {
                sb.append(StringUtils.SPACE);
            }
            sb.append(str);
            /*后补*/
            if (midRemain > 0) {
                for (int index = sb.length(); index < length; index++) {
                    sb.append(StringUtils.SPACE);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return sb.toString();
    }

    // rgb
    private void generateRGbQuickView(String path, double[][]... matDatas) {
        List<Mat> mergeMatList = new ArrayList<Mat>();
        for (double[][] matData : matDatas) {
            Mat mat = MatUtil.getLinearMatByArray(matData, CvType.CV_8U);
            mergeMatList.add(mat);
        }
        Mat merge = new Mat();
        Core.merge(mergeMatList, merge);
        Mat dstMat = new Mat();
        Imgproc.resize(merge, dstMat, new Size(1024, 1024));
        Imgcodecs.imwrite(path + ".jpg", dstMat);
        Mat thumbMat = new Mat();
        Imgproc.resize(dstMat, thumbMat, new Size(256, 256));
        Imgcodecs.imwrite(path + "_thumb.jpg", thumbMat);
    }

    // rgb
    private void generateRGbQuickView(String path, List<Mat> mergeMatList) {
        Mat merge = new Mat();
        Core.merge(mergeMatList, merge);
        Mat dstMat = new Mat();
        Imgproc.resize(merge, dstMat, new Size(1024, 1024));
        Imgcodecs.imwrite(path + ".jpg", dstMat);
        Mat thumbMat = new Mat();
        Imgproc.resize(dstMat, thumbMat, new Size(256, 256));
        Imgcodecs.imwrite(path + "_thumb.jpg", thumbMat);
    }

    private void generateRGbQuickView(String path, String outPath) {
        TimeInterval timer = DateUtil.timer();
        MatVo rcMatVo = MatUtil.showDataQuickMat(path);
        MatUtil.linearStretchWithData(rcMatVo, rcMatVo.getLineData(), 0.25, 255, 0.02, true);
        Mat dstMat = new Mat();
        Mat merge = MatUtil.getMatByArray64(rcMatVo.getLineData(), CvType.CV_64F);
        Imgproc.resize(merge, dstMat, new Size(1024, 1024));
        Imgcodecs.imwrite(outPath + ".jpg", dstMat);
        Mat thumbMat = new Mat();
        Imgproc.resize(dstMat, thumbMat, new Size(256, 256));
        Imgcodecs.imwrite(outPath + "_thumb.jpg", thumbMat);
        log.info("QuickView 生成耗时：{}", timer.interval());
    }

    private String transToNormalHex(String hexData, int bitLength, int moveIndex) {
        StringBuffer sb = new StringBuffer();
        for (int index = bitLength; index <= hexData.length(); index += bitLength) {
            String str = hexData.substring(index - bitLength, index);
            sb.append(str.substring(moveIndex));
        }
        return sb.toString();
    }

}
