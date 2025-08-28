package com.ht.cloud.dataHandler.process;

import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.utils.*;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.RegexUtil;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;

/**
 * @program: sat-manager-cloud
 * @description: 东方慧眼01星数传数据处理逻辑
 * @author: JiachengLai
 * @create: 2023-12-07
 **/
@Slf4j
public class DFHY01Process {

    public static void main(String[] args) {
        byte[] bytes = FileUtil.readBytes(new File("E:\\test_data\\frame\\地面站\\sam-458-excel\\485_6Fo.dat"));
        String hex = ByteUtil.toHex(bytes);
        DFHY01Process.extractGyroMeasurementFrames(hex);
        DFHY01Process.extractGnssMeasurementPackages(hex);
        DFHY01Process.extractStarSensorRawMeasurementFrames(hex);
        DFHY01Process.extractStarAttitudeDataFrames(hex);
    }

    /**
     * 从原始数传数据中提取测量数据包
     *
     * @param rawData 原始数传数据
     * @return 提取出的测量数据包
     */
    public static List<BPackageData> extractGnssMeasurementPackages(String rawData) {
        log.info("从原始数传数据中提取测量数据包");
        // 测量数据帧匹配
        String frameRegex = "(AA)(55)(11)(BB)(0000)(01)(.{4})(.*?)(66)(44)(12)";
        List<String> frames = RegexUtil.getAll(frameRegex, rawData);
        if (frames.isEmpty()) {
            return new ArrayList<>();
        }
        /* 测量数据包匹配 */
        List<BPackageData> packageDataList = new ArrayList<>();
        String pkgRegex = "(10)(E1|E2|F1|F3)(.{2})(0C)(.{8})(.{16})(.{684})(10)(03)";
        frames.forEach(frame -> {
            Matcher pkgMatcher = RegexUtil.getMatcher(pkgRegex, frame);
            if (!pkgMatcher.find()) {
                return;
            }
            // 包分类逻辑
            String pkgCode = pkgMatcher.group(2), packageData = pkgMatcher.group();
            switch (pkgCode) {
                case "E1", "E2" -> {
                    try {
                        packageDataList.add(new BPackageData(HexUtil.hexToBytes(packageData)
                                , SatelliteTimeUtil.calculateGpsTime(Integer.parseInt(pkgMatcher.group(5), 16), HexUtil.parseLong(pkgMatcher.group(6))),
                                pkgCode));
                    } catch (Exception e) {
                        log.error("【{} 测量数据包】 数据提取错误 {}", pkgCode, packageData);
                    }
                }
                case "F1", "F3" -> {
                    try {
                        packageDataList.add(new BPackageData(HexUtil.hexToBytes(packageData)
                                , SatelliteTimeUtil.calculateBDTTime(Integer.parseInt(pkgMatcher.group(5), 16), HexUtil.parseLong(pkgMatcher.group(6))),
                                pkgCode));
                    } catch (Exception e) {
                        log.error("【{} 测量数据包】 数据提取错误 {}", pkgCode, packageData);
                    }

                }
            }
        });
        log.info("从原始数传数据中提取测量数据包--结束,提取数量 {} ", packageDataList.size());
        return packageDataList;
    }

    /**
     * 从原始数传数据中提取三轴光纤陀螺原始测量数据包
     *
     * @param rawData 原始数传数据
     * @return 提取出的测量数据包
     */
    public static List<BPackageData> extractGyroMeasurementFrames(String rawData) {
        log.info("从原始数传数据中提取三轴光纤陀螺原始测量数据包");
        List<BPackageData> packageDataList = new ArrayList<>();
        // 数据帧匹配
        String frameRegex = "(0802C0)(11|12)(.{4})(.{4})(.*?)(FAFAFAFA)(1111|1212)";
        List<String> frames = RegexUtil.getAll(frameRegex, rawData);

        if (frames.isEmpty()) {
            return packageDataList;
        }
        /* 筛选包并拼接包数据域 */
        // 校验 & 归类
        List<GyroMeasurementFrame> packageAList = new ArrayList<>();
        List<GyroMeasurementFrame> packageBList = new ArrayList<>();
        frames.stream()
                .map(frame -> RegexUtil.getMatcher(frameRegex, frame))
                .filter(Matcher::find)
                .forEach(matcher -> {
                    // 对象封装
                    GyroMeasurementFrame pkg = GyroMeasurementFrame.builder()
                            .packetHeader(matcher.group(1))
                            .packetType(matcher.group(2))
                            .packetLength(matcher.group(3))
                            .packetCount(matcher.group(4))
                            .packetData(matcher.group(5))
                            .packetEndMarker(matcher.group(6))
                            .packetIdentifier(matcher.group(7))
                            .build();
                    // 校验包长度
                    String packetLength = pkg.getPacketLength();
                    String packetData = pkg.getPacketData();
                    String packetEndMarker = pkg.getPacketEndMarker();
                    String packetIdentifier = pkg.getPacketIdentifier();
                    if (!(Long.parseLong(packetLength, 16) << 1 == packetData.length() + packetEndMarker.length() + packetIdentifier.length())) {
                        return;
                    }
                    // 根据包类型归类
                    String packetType = pkg.getPacketType();
                    switch (packetType) {
                        case "11" -> packageAList.add(pkg);
                        case "12" -> packageBList.add(pkg);
                    }
                });

        /* 包数据拼接 */
        StringBuffer packageABuffer = new StringBuffer();
        StringBuffer packageBBuffer = new StringBuffer();
        packageAList.forEach(pkg -> packageABuffer.append(pkg.getPacketData()));
        packageBList.forEach(pkg -> packageBBuffer.append(pkg.getPacketData()));

        /* 匹配数传包 */
        final String pkgRegex = "(14)(01|02)(.{52})(.{2})";
        RegexUtil.getAll(pkgRegex, packageABuffer.toString()).stream().forEach(data -> {
            try {
                // 陀螺A原始测量数据包
                packageDataList.add(new BPackageData(HexUtil.hexToBytes(data)
                        , SatelliteTimeUtil.calcStarGyroDataTime(Integer.parseInt(data.substring(16 * 2, 20 * 2), 16), Integer.parseInt(data.substring(20 * 2, 24 * 2), 16)),
                        "01"));
            } catch (Exception e) {
                log.error("【陀螺A原始测量数据包】 数据提取错误 {}", data);
            }
        });
        RegexUtil.getAll(pkgRegex, packageBBuffer.toString()).stream().forEach(data -> {
            try {
                // 陀螺B原始测量数据包
                packageDataList.add(new BPackageData(HexUtil.hexToBytes(data)
                        , SatelliteTimeUtil.calcStarGyroDataTime(Integer.parseInt(data.substring(16 * 2, 20 * 2), 16), Integer.parseInt(data.substring(20 * 2, 24 * 2), 16)),
                        "02"));
            } catch (Exception e) {
                log.error("【陀螺B原始测量数据包】 数据提取错误 {}", data);
            }
        });
        log.info("从原始数传数据中提取三轴光纤陀螺原始测量数据包--结束,提取数量 {} ", packageDataList.size());
        return packageDataList;
    }

    /**
     * 从原始数传数据中提取星敏原始测量数据包。
     *
     * @param rawData 原始数传数据
     * @return 提取出的测量数据包
     */
    public static List<BPackageData> extractStarSensorRawMeasurementFrames(String rawData) {
        log.info("从原始数传数据中提取星敏原始测量数据包 ");
        final String frameRegex = "(0802C0)(13)(053E)(.{4})(.{848})(.{848})(.{976})(FAFAFAFA)(1313)";
        List<BPackageData> packageDataList = new ArrayList<>();
        AtomicLong count = new AtomicLong();
        RegexUtil.getAll(frameRegex, rawData)
                .forEach(frame -> {
                    Matcher matcher = RegexUtil.getMatcher(frameRegex, frame);
                    if (!matcher.find()) {
                        return;
                    }
                    // 星敏A原始测量数据包
                    String startSensorAPkg = matcher.group(5);// EA
                    extractStarSensorPackage(packageDataList, startSensorAPkg, 424 / 4, "EA");
                    // 星敏B原始测量数据包
                    String startSensorBPkg = matcher.group(6);// EB
                    extractStarSensorPackage(packageDataList, startSensorBPkg, 424 / 4, "EB");
                    // 星敏C原始测量数据包
                    String startSensorCPkg = matcher.group(7); // EC
                    extractStarSensorPackage(packageDataList, startSensorCPkg, 488 / 4, "EC");
                    count.addAndGet(24);
                });

        log.info("从原始数传数据中提取星敏原始测量数据包--结束,提取数量 {},错误数据 {} ", packageDataList.size(), count.get() - packageDataList.size());
        return packageDataList;
    }

    public static void extractStarSensorPackage(List<BPackageData> packageDataList, String calcData, int length, String packageCode) {
        Arrays.stream(StrUtil.split(calcData, length)).forEach(pkgData -> {
            switch (packageCode) {
                case "EA", "EB" -> {
                    if ("EB50".equals(pkgData.substring(0, 4))) {
                        try {
                            packageDataList.add(new BPackageData(HexUtil.hexToBytes(pkgData)
                                    , SatelliteTimeUtil.calcStarAttitudeDataTime(Integer.parseInt(pkgData.substring(19 * 2, 23 * 2), 16), Integer.parseInt(pkgData.substring(23 * 2, 26 * 2), 16)),
                                    packageCode));
                        } catch (Exception e) {
                            log.error("【陀螺 {} 原始测量数据包】 数据提取错误 {}", packageCode, pkgData);
                        }
                    }
                }
                default -> {
                    if ("F190".equals(pkgData.substring(0, 4))) {
                        try {
                            packageDataList.add(new BPackageData(HexUtil.hexToBytes(pkgData)
                                    , SatelliteTimeUtil.calcStarAttitudeDataTime(Integer.parseInt(pkgData.substring(9 * 2, 13 * 2), 16), Integer.parseInt(pkgData.substring(13 * 2, 16 * 2), 16)),
                                    packageCode));
                        } catch (Exception e) {
                            log.error("【星敏C原始测量数据包】 数据提取错误 {}", pkgData);
                        }

                    }
                }
            }
        });
    }


    /**
     * 从原始数传数据中提取星上姿态数据包(182)3+1+2+2  (*) + 6
     *
     * @param rawData 原始数传数据
     * @return 提取出的星上姿态数据包
     */
    public static List<BPackageData> extractStarAttitudeDataFrames(String rawData) {
        log.info("从原始数传数据中提取星上姿态数据包");
        List<BPackageData> packageDataList = new ArrayList<>();
        final String frameRegex = "(0802C0)(14)(00AE)(.{4})(.{336})(FAFAFAFA)(1414)";
        RegexUtil.getAll(frameRegex, rawData)
                .forEach(frame -> {
                    Matcher matcher = RegexUtil.getMatcher(frameRegex, frame);
                    if (!matcher.find()) {
                        return;
                    }
                    String pkgData = matcher.group(5);
                    try {
                        packageDataList.add(new BPackageData(HexUtil.hexToBytes(matcher.group(0))
                                , SatelliteTimeUtil.calcStarAttitudeDataTime(Integer.parseInt(pkgData.substring(0, 4 * 2), 16), Integer.parseInt(pkgData.substring(4 * 2, 7 * 2), 16)),
                                "ED"));
                    } catch (Exception e) {
                        log.error("【原始数传数据中提取星上姿态数据包】 数据提取错误 {}", pkgData);
                    }

                });
        log.info("从原始数传数据中提取星上姿态数据包--结束,提取数量 {} ", packageDataList.size());
        return packageDataList;
    }

    @Data
    @Builder
    public static class GyroMeasurementFrame {
        /**
         * 数据包的主导头
         * 0x0802C0
         */
        private String packetHeader;

        /**
         * 数据包的类型
         * 0x11：三轴陀螺A
         * 0x12：三轴陀螺B
         */
        private String packetType;

        /**
         * 数据包的长度
         * 包长度：N=29*M+6
         * 此处填入除主导头外的有效数据域和包尾字节总和
         */
        private String packetLength;

        /**
         * 数据包的计数
         * 包计数值，0~65535
         */
        private String packetCount;

        /**
         * 数据包的有效数据域
         * 陀螺原始测量数据单帧数据体DATA的定义见表 4-7
         */
        private String packetData;

        /**
         * 数据包的结束标识字
         * 0xFAFAFAFA
         */
        private String packetEndMarker;

        /**
         * 数据包的标识
         * 0x1111：三轴陀螺A
         * 0x1212：三轴陀螺B
         */
        private String packetIdentifier;
    }
}
