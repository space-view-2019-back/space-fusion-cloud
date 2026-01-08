package com.ht.cloud.handle;

import cn.hutool.core.io.FileUtil;
import com.ht.cloud.model.bo.*;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.util.MatUtil;
import com.ht.cloud.util.ServiceUtil;
import lombok.extern.slf4j.Slf4j;
import org.gdal.gdal.gdal;
import org.opencv.core.*;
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
import java.io.*;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class MD1ImageProcessor extends ImageProcessor {

    public MD1ImageProcessor(BSatellite satellite, DataTransFileInfo fileInfo) {
        super(satellite, fileInfo);
    }

    // 波段号,存储每个数据包的波段数据
    private Map<Integer, BandDataInfo> bandDataMap = new HashMap<>();

    private ImageConfig imageConfig;

    private AssistCacheData assistCacheData = new AssistCacheData();

    private int CHECK_DATA_LENGTH = 1946 * 2;

    private org.gdal.gdal.Driver oDriver;

    private String read(InputStream in, int length) throws Exception {
        byte[] byteContent = new byte[length / 2];
        in.read(byteContent);
        return new String(HexUtil.encodeHex(byteContent));
    }

    @Override
    public void startParse() {
        init();
        this.imageConfig.setOutPath(fileInfo.getOutPath());
        String syncHeader = "080cc0";
        File dataFile = FileUtil.file(fileInfo.getSroucePath());
//        String tifName = "MD_"+ dataFile.getName().substring(3, 23).replaceAll("-", "_");
        String tiffName = "MD_L1A.tif" + dataFile.getName().replaceAll(".", "");
        int byteIndex = 0, checkCount = 0, bIndex = 1;
        StringBuffer imgBuffer = new StringBuffer();
        InputStream in = null;
        try {
            // 一次读多个字节
            byte[] byteContent = new byte[CHECK_DATA_LENGTH / 2];
            in = new FileInputStream(dataFile);
            while ((byteIndex = in.read(byteContent)) != -1) {
                String hexData = new String(HexUtil.encodeHex(byteContent));
                /*匹配辅助文件开始的位置*/
                int headerIndex = hexData.indexOf(syncHeader);
                if (headerIndex == -1) {
                    continue;
                }
                hexData = hexData.substring(headerIndex);
                // 不足文件长度,追加读取内容
                if (hexData.length() < CHECK_DATA_LENGTH) {
                    hexData = hexData += read(in, CHECK_DATA_LENGTH - hexData.length());
                }
//                log.info("hexData {}",hexData);
                hexData = hexData.substring(syncHeader.length());
//                log.info("valData {}",hexData);
                // 包类型（1个字节）：AA(170)辅助数据，BB(187)图像数据
                String packageTypeCode = StrUtil.subWithLength(hexData, 0, 1 * 2);
                Integer plcount = subWithLengthToLong(hexData, 3 * 2, 2 * 2).intValue();
                // 尾包标识（2个字节）,1111H 非尾包 FFFFH尾包
                String endFlag = StrUtil.subWithLength(hexData, 13 * 2, 2 * 2);
//                log.info("ppx {}",endFlag);
//                printlnLog("C:\\Users\\AA\\Desktop\\test\\log\\check.txt", "包计数 ==>{}"+plcount);
                if ("ffff".equals(endFlag)) {
                    log.info("{} ppx 尾包 包计数{}", plcount, checkCount);
                    // 需要末尾补FF
                    String addHexData = hexData;
                    if (hexData.indexOf(syncHeader) != -1) {
                        addHexData = hexData.substring(hexData.indexOf(syncHeader));
                        // 处理图片数据
                        hexData = StrUtil.padAfter(hexData.substring(0, hexData.indexOf(syncHeader)), CHECK_DATA_LENGTH, "F");
                        hexData = addHexData + read(in, CHECK_DATA_LENGTH - addHexData.length() - syncHeader.length());
                        log.info("ppx {},辅助数据包 {}", hexData.length(), hexData);
                        packageTypeCode = StrUtil.subWithLength(hexData, 3 * 2, 1 * 2);
                        plcount = subWithLengthToLong(hexData, 6 * 2, 2 * 2).intValue();
                        hexData = hexData.substring(syncHeader.length());
                    }
                    if (checkCount >= 22000) {
                        hexData = StrUtil.subWithLength(hexData, 15 * 2, 1920 * 2);
                        imgBuffer.append(new String(HexUtil.encodeHex(trans16Bytes(HexUtil.hexToBytes(hexData)))));
                        BandDataInfo bandData = bandDataMap.get(plcount + 1);
                        Mat raw_image = new Mat(bandData.getTiffInfo().getHeight(), bandData.getTiffInfo().getWidth() * 2, CvType.CV_8U);
                        int calcIndex = 0, wcIndex = bandData.getTiffInfo().getWidth() * 4;
                        for (int hIndex = 0; hIndex < bandData.getTiffInfo().getHeight(); hIndex++) {
                            try {
                                String wData = imgBuffer.substring(calcIndex, calcIndex + wcIndex);
                                raw_image.put(hIndex, 0, HexUtil.hexToDouble8(wData));
                            } catch (Exception e) {
                                log.error(e.getMessage(), e);
                                break;
                            }
                            calcIndex += wcIndex;
                        }

                        String tiffFolderName = String.format("%03d", bIndex);
                        String folderPath = imageConfig.getOutPath() + File.separator + tiffFolderName;
                        File folderFile = FileUtil.file(folderPath);
                        if (!folderFile.exists()) {
                            folderFile.mkdirs();
                            log.info("{} 不存在,创建", folderPath);
                        }
                        String tiffPath = folderPath + File.separator + tiffName;
                        Mat mdMat = createMdMat(raw_image);
                        Imgcodecs.imwrite(tiffPath, mdMat);

                        List<Mat> mergeMatList = new ArrayList<Mat>();
                        List<Mat> rgbList = new ArrayList<>();
                        Core.split(mdMat, rgbList);
                        for (Mat rMat : rgbList) {
                            Mat mat = MatUtil.getLinearMatByArray(rMat);
                            mergeMatList.add(mat);
                        }
                        Mat merge = new Mat();
                        Core.merge(mergeMatList, merge);

                        Mat jpgMat = new Mat();
                        Imgproc.resize(merge, jpgMat, new Size(1920, 1080));
                        Imgcodecs.imwrite(tiffPath.replaceAll(".tif", ".jpg"), jpgMat);

                        Mat thuJpgMat = new Mat();
                        Imgproc.resize(merge, thuJpgMat, new Size(480, 270));
                        Imgcodecs.imwrite(tiffPath.replaceAll(".tif", "_thumb.jpg"), thuJpgMat);
//                        generateTiffXml(folderPath, tiffName, bIndex);
                        resetAssistCacheData();
                        imgBuffer.setLength(0);
                        bIndex++;
                    }
                    checkCount = 0;
                }
                String hexData2 = StrUtil.subWithLength(hexData, 15 * 2, 1920 * 2);
//                //辅助数据
                if (plcount.equals(checkCount)) {
                    imgBuffer.append(new String(HexUtil.encodeHex(trans16Bytes(HexUtil.hexToBytes(hexData2)))));
                    if ("bb".equals(packageTypeCode)) {
//                        log.info("{} ppx 图像数据包 {}",endFlag,plcount);
                    } else if ("aa".equals(packageTypeCode)) {
//                        log.info("{} ppx 辅助据包 {}",endFlag,plcount);
                        handlerAssistData(hexData2);
                    }
                    checkCount++;
                } else {
                    int subSize = plcount - checkCount;
                    if (subSize < 50 && subSize > 0) {
                        checkCount++;
                        imgBuffer.append(new String(HexUtil.encodeHex(trans16Bytes(HexUtil.hexToBytes(hexData2)))));
                        log.info("当前计数{}==>> 校验计数{} 图形包缺失 补0操作。。==》》{}", plcount, checkCount, subSize);
                        for (int addIndex = 0; addIndex < subSize; addIndex++) {
                            imgBuffer.append(StrUtil.padAfter("", 1920 * 2 / 3 * 4, "0"));
                            checkCount++;
                        }
                    }
                }
                if (plcount < 5000 && plcount > 0 && checkCount == 0) {
                    log.info("补0操作。。==》》{}", plcount);
                    for (int addIndex = 0; addIndex < plcount; addIndex++) {
                        imgBuffer.append(StrUtil.padAfter("", 1920 * 2 / 3 * 4, "0"));
                    }
                    imgBuffer.append(new String(HexUtil.encodeHex(trans16Bytes(HexUtil.hexToBytes(hexData2)))));
                    checkCount = plcount + 1;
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
    }

    public static void printlnLog(String path, String log) {
        File f = new File(path);
        try {
            FileWriter fw = new FileWriter(f, true);
            PrintWriter pw = new PrintWriter(fw);
            pw.println(log);
            pw.flush();
            pw.close();
        } catch (Exception e) {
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

//        DEnumerate dbEnum = ServiceUtil.getEnumerateService().lambdaQuery().eq(DEnumerate::getLabel, "MD1_CFG").one();
//        this.imageConfig =JacksonUtil.parseObject(dbEnum.getValue(), ImageConfig.class);
        this.imageConfig = JacksonUtil.parseObject("{\"width\":7680,\"height\":4320,\"repeatHeight\":1264,\"swidth\":1280,\"sheight\":1024,\"srepeatHeight\":200,\"outPath\":\"G:/out/temp_10/\"}", ImageConfig.class);

        BandDataInfo bandData25920 = new BandDataInfo(0);
        BandTiffInfo bandTiffInfo25920 = new BandTiffInfo(imageConfig.getWidth(), imageConfig.getHeight(), imageConfig.getRepeatHeight());
        bandData25920.setTiffInfo(bandTiffInfo25920);

        BandDataInfo bandData1024 = new BandDataInfo(0);
        BandTiffInfo bandTiffInfo1024 = new BandTiffInfo(imageConfig.getSWidth(), imageConfig.getSHeight(), imageConfig.getSRepeatHeight());
        bandData1024.setTiffInfo(bandTiffInfo1024);

        bandDataMap.put(25920, bandData25920);
        bandDataMap.put(1024, bandData1024);
    }

    private static Mat createMdMat(Mat image) {
        log.info("image {} X {}", image.cols(), image.rows());
        Mat imageT = image.t();
        imageT.convertTo(imageT, CvType.CV_32S);
        if (imageT.rows() % 2 != 0) {
            log.error("数据错误");
            return null;
        }
        Mat highMat = new Mat(imageT.rows() / 2, imageT.cols(), CvType.CV_32S);
        Mat lowMat = new Mat(imageT.rows() / 2, imageT.cols(), CvType.CV_32S);
        int hRow = 0, lRow = 0;
        for (int rowIndex = 0; rowIndex < imageT.rows(); rowIndex++) {
            int[] imgTval = new int[imageT.cols()];
            imageT.get(rowIndex, 0, imgTval);
            if (rowIndex % 2 == 0) {
                highMat.put(hRow, 0, imgTval);
                hRow++;
            } else {
                lowMat.put(lRow, 0, imgTval);
                lRow++;
            }
        }
        Mat highMatT = highMat.t();
        Mat lowMatT = lowMat.t();

        Mat retMat = new Mat();
        Core.add(highMatT, lowMatT.mul(new MatOfDouble(256.0)), retMat);

        log.info("retMat {} X {}", retMat.cols(), retMat.rows());

        Mat retMat16 = new Mat(retMat.rows(), retMat.cols(), CvType.CV_16U);
        retMat.convertTo(retMat16, CvType.CV_16U);

        Mat rgbMat = new Mat(retMat.rows(), retMat.cols(), CvType.CV_16U);
        Imgproc.cvtColor(retMat16, rgbMat, Imgproc.COLOR_BayerGB2RGB);

        return trans8BitMat(rgbMat);
    }

    private static Mat trans8BitMat(Mat rgb) {
        List<Mat> rgbList = new ArrayList<>();
        // BGR
        Core.split(rgb, rgbList);
        // 调整BGR三个通道的增益
        double[] rgbArray = {1.5206, 1.0, 2.4934};
        for (int rIndex = 0; rIndex < rgbList.size(); rIndex++) {
            Mat dataMat = rgbList.get(rIndex);
            double rgbK = rgbArray[rIndex];
            for (int rowIndex = 0; rowIndex < dataMat.rows(); rowIndex++) {
                short[] getValArray = new short[dataMat.cols()], putValArray = new short[dataMat.cols()];
                dataMat.get(rowIndex, getValArray.length, getValArray);
                for (int vIndex = 0; vIndex < getValArray.length; vIndex++) {
                    putValArray[vIndex] = (short) Math.floor(((getValArray[vIndex] >> 4) & 0xFF) * rgbK);
                }
            }
        }
        // 调整RGB三个通道的值
//        List<Mat> mergeMatList = new ArrayList<Mat>();
        Mat merge = new Mat();
//        //合并三通道
        Core.merge(rgbList, merge);
        return merge;
    }

    public static byte[] trans16Bytes(byte[] btyeArr) {
        byte[] transArr = new byte[btyeArr.length / 3 * 4];
        int tranIndex = 0;
        for (int index = 0; index < btyeArr.length; index += 3) {
            tranIndex += 4;
            transArr[tranIndex - 4] = btyeArr[index];
            transArr[tranIndex - 3] = (byte) (btyeArr[index + 1] & 0b00001111);
            transArr[tranIndex - 2] = (byte) ((btyeArr[index + 2] << 4) + (btyeArr[index + 1] >> 4 & 0x0f));
            transArr[tranIndex - 1] = (byte) ((btyeArr[index + 2] >> 4 & 0x0f));
        }
        return transArr;
    }

    private void resetAssistCacheData() {
        removeListElement(assistCacheData.getAttitudeDataList(), 0);
        removeListElement(assistCacheData.getSensorADataList(), 0);
        removeListElement(assistCacheData.getCameraDataList(), 0);
        removeListElement(assistCacheData.getGnssDataList(), 0);
    }

    private void removeListElement(List<?> list, Integer endIndex) {
        for (int index = 0; index < endIndex; index++) {
            list.remove(0);
        }
    }

    public String ECEFtoWGS84(double x, double y, double z) {
        double a, b, c, d;
        double longitude;// 经度
        double latitude;// 纬度
        double altitude;// 海拔高度
        double p, q;
        double N;
        a = 6378137.0;
        b = 6356752.31424518;
        c = Math.sqrt(((a * a) - (b * b)) / (a * a));
        d = Math.sqrt(((a * a) - (b * b)) / (b * b));
        p = Math.sqrt((x * x) + (y * y));
        q = Math.atan2((z * a), (p * b));
        longitude = Math.atan2(y, x);
        latitude =
                Math.atan2((z + (d * d) * b * Math.pow(Math.sin(q), 3)), (p - (c * c) * a * Math.pow(Math.cos(q), 3)));
        N = a / Math.sqrt(1 - ((c * c) * Math.pow(Math.sin(latitude), 2)));
        altitude = (p / Math.cos(latitude)) - N;
        longitude = longitude * 180.0 / Math.PI;
        latitude = latitude * 180.0 / Math.PI;
        return longitude + "," + latitude + "," + altitude;
    }

    private void generateTiffXml(String folder, String tifName, int index) throws Exception {
        AssistXmlData data = new AssistXmlData();
        data.initMd();

        tifName = tifName.substring(tifName.lastIndexOf("/") + 1);
        data.setXmlName(tifName.replaceAll(".tif", ".xml"));
//      data.setReceiveStation(data.getXmlName().substring(data.getXmlName().lastIndexOf("_")+1));
        data.setFrameIndexofTask(String.valueOf(index));
        data.setImageName(tifName);
        data.setProductID(data.getImageName().substring(data.getImageName().indexOf(".") + 1));

        Integer centerIndex = 0;

        CameraData centerCam = assistCacheData.getCameraDataList().get(centerIndex);
        LocalDateTime imageTime = DateUtil.toLocalDateTime(centerCam.getImageTimestamp().longValue() * 1000);
        data.setImageName(DateUtil.format(imageTime, "yyyy-MM-dd'T'HH:mm:ss"));
        imageTime.plusHours(8);
        data.setProduceTime(DateUtil.format(imageTime, "yyyy-MM-dd'T'HH:mm:ss"));

        GnssData centerGnss = assistCacheData.getGnssDataList().get(0);
        data.setSatelliteX(centerGnss.getSatelliteX().toString());
        data.setSatelliteY(centerGnss.getSatelliteY().toString());
        data.setSatelliteZ(centerGnss.getSatelliteZ().toString());
        data.setSatelliteVelX(centerGnss.getSatelliteVelX().toString());
        data.setSatelliteVelY(centerGnss.getSatelliteVelY().toString());
        data.setSatelliteVelZ(centerGnss.getSatelliteVelZ().toString());
        String[] satInfo = ECEFtoWGS84(Double.valueOf(data.getSatelliteX()), Double.valueOf(data.getSatelliteY()), Double.valueOf(data.getSatelliteZ())).split(",");
        data.setSatelliteLat(satInfo[1]);
        data.setSatelliteLon(satInfo[0]);
        data.setSatelliteAlt(satInfo[2]);
        data.setSemimajorAxis(centerGnss.getSemimajor_axis());
        data.setEccentricity(centerGnss.getEccentricity());
        data.setInclination(centerGnss.getInclination());
        data.setRAAN(centerGnss.getAscending_node());
        data.setArgumentofPeriapsis(centerGnss.getArgument_perigee());
        data.setMeanAnomaly(centerGnss.getMean_anomaly());
        data.setCenterLatitude(centerGnss.getImageR_latitude());
        data.setCenterLongitude(centerGnss.getImageR_longitude());
//        ShapeFileWriterUtils.writePointData(folder+"/"+tifName.replaceAll(".tif",".shp"),Point.class, Double.valueOf(centerGnss.getImageR_longitude()), Double.valueOf(centerGnss.getImageR_longitude()));
        AttitudeData centerAtt = assistCacheData.getAttitudeDataList().get(0);
        data.setRoll(centerAtt.getRoll());
        data.setPitch(centerAtt.getPitch());
        data.setYaw(centerAtt.getYaw());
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
                if (field.get(data) != null) {
                    Element name = document.createElement(field.getName());
                    name.setTextContent("" + field.get(data));
                    metadata.appendChild(name);
                }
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
        tf.transform(new DOMSource(document), new StreamResult(new File(folder.concat("/").concat(data.getXmlName()))));
    }

    private void handlerAssistData(String hexData) {
        if ("eb90".equals(StrUtil.subWithLength(hexData, 0, 2 * 2))) {
            String cameraAssistData = StrUtil.subWithLength(hexData, 0, 78 * 2), satAssData = StrUtil.subWithLength(hexData, 78 * 2, 106 * 2);
            generateCameraFile(cameraAssistData);
            /* 处理辅助数据信息,并标记当前的谱段的拍摄时间*/
            handlerSatelliteAssistData(satAssData);
        }
    }


    private void handlerSatelliteAssistData(String hexData) {
        generateGnssFile(StrUtil.subWithLength(hexData, 0, 55 * 2), StrUtil.subWithLength(hexData, 98 * 2, 8 * 2));
        generateAttitudeFile(StrUtil.subWithLength(hexData, 55 * 2, 43 * 2));
    }

    private GnssData generateGnssFile(String hexData, String imgHexData) {
        GnssData data = generateGnssData(hexData, imgHexData);
        assistCacheData.getGnssDataList().add(data);
        return data;
    }


    private BigDecimal transToBigDecimal(String hexVal) {
        try {
            Long l = Long.parseLong(hexVal, 16);
            /* 若值中有科学计数e */
            BigDecimal bigDecimal = BigDecimal.valueOf(Float.intBitsToFloat(l.intValue()));
            return bigDecimal.setScale(6, BigDecimal.ROUND_HALF_DOWN);
        } catch (Exception e) {
            log.info(hexVal, e);
        }
       throw new InvalidParamException("error");
    }

    private GnssData generateGnssData(String hexData, String imgHexData) {
        GnssData data = new GnssData();
        try {
            data.setUTC_total_second(subWithLengthTo16String(hexData, 0 * 2, 4 * 2));
            data.setUTC_total_ms(subWithLengthTo16String(hexData, 4 * 2, 2 * 2));
            data.setCheckKey(data.getUTC_total_second().concat(data.getUTC_total_ms()));
            data.setSatelliteX(transToBigDecimal(StrUtil.subWithLength(hexData, 6 * 2, 4 * 2)));
            data.setSatelliteY(transToBigDecimal(StrUtil.subWithLength(hexData, 10 * 2, 4 * 2)));
            data.setSatelliteZ(transToBigDecimal(StrUtil.subWithLength(hexData, 14 * 2, 4 * 2)));
            data.setSatelliteVelX(transToBigDecimal(StrUtil.subWithLength(hexData, 18 * 2, 4 * 2)));
            data.setSatelliteVelY(transToBigDecimal(StrUtil.subWithLength(hexData, 22 * 2, 4 * 2)));
            data.setSatelliteVelZ(transToBigDecimal(StrUtil.subWithLength(hexData, 26 * 2, 4 * 2)));
            // 只有经纬度
            data.setImageR_longitude(transToFloat(StrUtil.subWithLength(imgHexData, 0 * 2, 4 * 2)).toString());
            data.setImageR_latitude(transToFloat(StrUtil.subWithLength(imgHexData, 4 * 2, 4 * 2)).toString());
        } catch (Exception e) {
            log.error("Exception generateGnssData :{}", hexData);
        }
        return data;
    }

    private void generateAttitudeFile(String hexData) {
        AttitudeData data = generateAttitudeData(hexData);
        assistCacheData.getAttitudeDataList().add(data);
    }

    private AttitudeData generateAttitudeData(String hexData) {
//        log.info("generateAttitudeData :{}",hexData);
        AttitudeData data = new AttitudeData();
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
        return data;
    }

    private String transToFloat(String hexVal) {
        try {
            Long l = Long.parseLong(hexVal, 16);
            /* 若值中有科学计数e */
            BigDecimal bigDecimal = new BigDecimal(Float.intBitsToFloat(l.intValue()));
            return bigDecimal.setScale(6, BigDecimal.ROUND_HALF_DOWN).toString();
        } catch (Exception e) {
            log.info(hexVal, e);
        }
       throw new InvalidParamException("error");
    }

    private CameraData generateCameraFile(String cameraData) {
        CameraData data = generateCameraAssistData(cameraData);
        data.calcImageTime();
        assistCacheData.getCameraDataList().add(data);
        return data;
    }

    /**
     * @param cameraData 辅助数据
     * @return
     */
    private CameraData generateCameraAssistData(String cameraData) {
        CameraData data = new CameraData();
        data.setPulse_count(subWithLengthToLong(cameraData, 4 * 2, 4 * 2).toString());
        data.setLocal_count(subWithLengthToLong(cameraData, 8 * 2, 2 * 2).toString());
        return data;
    }


    private Long subWithLengthToLong(String hexData, int fromIndex, int length) {
        return Long.valueOf(StrUtil.subWithLength(hexData, fromIndex, length), 16);
    }

    private String subWithLengthTo16String(String hexData, int fromIndex, int length) {
        return Long.valueOf(StrUtil.subWithLength(hexData, fromIndex, length), 16).toString();
    }
}
