package com.ht.cloud.utils;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.model.bo.ais.AisExtractConfig;
import com.ht.cloud.model.bo.ais.AisExtractResult;
import com.ht.cloud.model.entity.BSatellite;
import com.sf.core.utils.*;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
public class AisExtractUtil {
    public final static Map<String, String> AIS_SIX_BIT_TO_CHAR = new HashMap<>();
    private static final List<Integer> cxyAisTypeList = Arrays.asList(1, 2, 3, 4, 5, 18, 19, 21, 24, 27);
    private final static Map<String, String> AIS_CHAR_TO_SIX_BIT = new HashMap<>();
    //    private static final List<Integer> qxAisTypeList = Arrays.asList(1,2,3,5,27,4,18,19,21,24);
    private static List<Integer> qxAisTypeList = new ArrayList<>();

    static {
        AIS_CHAR_TO_SIX_BIT.put("0", "000000"); // 0
        AIS_CHAR_TO_SIX_BIT.put("1", "000001"); // 1
        AIS_CHAR_TO_SIX_BIT.put("2", "000010"); // 2
        AIS_CHAR_TO_SIX_BIT.put("3", "000011"); // 3
        AIS_CHAR_TO_SIX_BIT.put("4", "000100"); // 4
        AIS_CHAR_TO_SIX_BIT.put("5", "000101"); // 5
        AIS_CHAR_TO_SIX_BIT.put("6", "000110"); // 6
        AIS_CHAR_TO_SIX_BIT.put("7", "000111"); // 7
        AIS_CHAR_TO_SIX_BIT.put("8", "001000"); // 8
        AIS_CHAR_TO_SIX_BIT.put("9", "001001"); // 9
        AIS_CHAR_TO_SIX_BIT.put(":", "001010"); // 10
        AIS_CHAR_TO_SIX_BIT.put(";", "001011"); // 11
        AIS_CHAR_TO_SIX_BIT.put("<", "001100"); // 12
        AIS_CHAR_TO_SIX_BIT.put("=", "001101"); // 13
        AIS_CHAR_TO_SIX_BIT.put(">", "001110"); // 14
        AIS_CHAR_TO_SIX_BIT.put("?", "001111"); // 15
        AIS_CHAR_TO_SIX_BIT.put("@", "010000"); // 16
        AIS_CHAR_TO_SIX_BIT.put("A", "010001"); // 17
        AIS_CHAR_TO_SIX_BIT.put("B", "010010"); // 18
        AIS_CHAR_TO_SIX_BIT.put("C", "010011"); // 19
        AIS_CHAR_TO_SIX_BIT.put("D", "010100"); // 20
        AIS_CHAR_TO_SIX_BIT.put("E", "010101"); // 21
        AIS_CHAR_TO_SIX_BIT.put("F", "010110"); // 22
        AIS_CHAR_TO_SIX_BIT.put("G", "010111"); // 23
        AIS_CHAR_TO_SIX_BIT.put("H", "011000"); // 24
        AIS_CHAR_TO_SIX_BIT.put("I", "011001"); // 25
        AIS_CHAR_TO_SIX_BIT.put("J", "011010"); // 26
        AIS_CHAR_TO_SIX_BIT.put("K", "011011"); // 27
        AIS_CHAR_TO_SIX_BIT.put("L", "011100"); // 28
        AIS_CHAR_TO_SIX_BIT.put("M", "011101"); // 29
        AIS_CHAR_TO_SIX_BIT.put("N", "011110"); // 30
        AIS_CHAR_TO_SIX_BIT.put("O", "011111"); // 31
        AIS_CHAR_TO_SIX_BIT.put("P", "100000"); // 32
        AIS_CHAR_TO_SIX_BIT.put("Q", "100001"); // 33
        AIS_CHAR_TO_SIX_BIT.put("R", "100010"); // 34
        AIS_CHAR_TO_SIX_BIT.put("S", "100011"); // 35
        AIS_CHAR_TO_SIX_BIT.put("T", "100100"); // 36
        AIS_CHAR_TO_SIX_BIT.put("U", "100101"); // 37
        AIS_CHAR_TO_SIX_BIT.put("V", "100110"); // 38
        AIS_CHAR_TO_SIX_BIT.put("W", "100111"); // 39
        AIS_CHAR_TO_SIX_BIT.put("`", "101000"); // 40
        AIS_CHAR_TO_SIX_BIT.put("a", "101001"); // 41
        AIS_CHAR_TO_SIX_BIT.put("b", "101010"); // 42
        AIS_CHAR_TO_SIX_BIT.put("c", "101011"); // 43
        AIS_CHAR_TO_SIX_BIT.put("d", "101100"); // 44
        AIS_CHAR_TO_SIX_BIT.put("e", "101101"); // 45
        AIS_CHAR_TO_SIX_BIT.put("f", "101110"); // 46
        AIS_CHAR_TO_SIX_BIT.put("g", "101111"); // 47
        AIS_CHAR_TO_SIX_BIT.put("h", "110000"); // 48
        AIS_CHAR_TO_SIX_BIT.put("i", "110001"); // 49
        AIS_CHAR_TO_SIX_BIT.put("j", "110010"); // 50
        AIS_CHAR_TO_SIX_BIT.put("k", "110011"); // 51
        AIS_CHAR_TO_SIX_BIT.put("l", "110100"); // 52
        AIS_CHAR_TO_SIX_BIT.put("m", "110101"); // 53
        AIS_CHAR_TO_SIX_BIT.put("n", "110110"); // 54
        AIS_CHAR_TO_SIX_BIT.put("o", "110111"); // 55
        AIS_CHAR_TO_SIX_BIT.put("p", "111000"); // 56
        AIS_CHAR_TO_SIX_BIT.put("q", "111001"); // 57
        AIS_CHAR_TO_SIX_BIT.put("r", "111010"); // 58
        AIS_CHAR_TO_SIX_BIT.put("s", "111011"); // 59
        AIS_CHAR_TO_SIX_BIT.put("t", "111100"); // 60
        AIS_CHAR_TO_SIX_BIT.put("u", "111101"); // 61
        AIS_CHAR_TO_SIX_BIT.put("v", "111110"); // 62
        AIS_CHAR_TO_SIX_BIT.put("w", "111111"); // 63
        reversalAisChar();
    }

    public static List<Integer> getQxAisTypeList() {
        return qxAisTypeList;
    }

    public static List<Integer> getCxwAisTypeList() {
        return cxyAisTypeList;
    }

    public static Map<Integer, AtomicInteger> transAisTotalMap(List<Integer> aisTypeList) {
        Map<Integer, AtomicInteger> msgTotalMap = new HashMap<>();
        aisTypeList.forEach(aisType -> {
            msgTotalMap.put(aisType, new AtomicInteger(0));
        });
        return msgTotalMap;
    }

    public static Map<Integer, AtomicInteger> transCxwAisTotalMap() {
        return transAisTotalMap(Boolean.TRUE);
    }

    public static Map<Integer, AtomicInteger> transAisTotalMap(Boolean pushToCxy) {
        return transAisTotalMap(pushToCxy ? cxyAisTypeList : qxAisTypeList);
    }

    public static AisExtractResult extAisBinMsg(String hexData, AisExtractConfig extractConfig, boolean pushToCxy) {
        long nowTime = System.currentTimeMillis() / 1000;
        String aisRegex = "B87E(0)(.{1})(.*?)(" + extractConfig.getAisEndMark() + ")";
//        String aisRegex = "B87E(.{2})(.*?)("+extractConfig.getAisEndMark()+")";
        StringBuffer buffer = new StringBuffer();
        AtomicInteger totalCount = new AtomicInteger(0);
        // 帧头
        int minLength = (extractConfig.getDataIdx() + 1 + 2) * 2;
        List<String> aisDataList = RegexUtil.getAll(aisRegex, hexData);
        AtomicLong startTimeSec = new AtomicLong(), endTimeSec = new AtomicLong();
        AisExtractResult extractResult = new AisExtractResult(extractConfig.getSatId());
        extractResult.setMsgTotalMap(transAisTotalMap(pushToCxy));
        aisDataList.stream()
                .filter(value -> value.length() > minLength)
                .forEach(data -> {
                    int endIdx = data.lastIndexOf(extractConfig.getAisEndMark());
                    String calcData = data.substring(extractConfig.getStartIdx(), endIdx);
                    try {
                        String aisData = HexUtil.hex2Bin(calcData.substring(extractConfig.getDataIdx()));
                        // 非正常数据直接跳过
                        Integer messageType = Integer.parseInt(aisData.substring(0, 6), 2);
                        if (extractResult.getMsgTotalMap().containsKey(messageType)) {
                            Long startTime = Long.parseLong(calcData.substring(0, 8), 16);
                            Long endTime = Long.parseLong(calcData.substring(8, 12), 16) / 1000;
                            Long total = startTime + endTime;
                            long dataTime = total + extractConfig.getGnssDateTime();
                            if (dataTime > nowTime) {
                                log.error("{} 异常星时 {}", extractConfig.getSatCode(), data);
                                return;
                            }
                            if (startTimeSec.get() == 0L) {
                                startTimeSec.set(dataTime);
                            }
                            endTimeSec.set(dataTime);
                            extractResult.getMsgTotalMap().get(messageType).incrementAndGet();
                            buffer.append(aisData).append(StrUtil.AT).append(dataTime);
                            if (pushToCxy) {
                                buffer.append(StrUtil.AT).append(messageType);
                            }
                            buffer.append(StrUtil.LF);
                            totalCount.incrementAndGet();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });

        if (totalCount.get() > 0) {
            extractResult.putBinDataInfo(Instant.ofEpochSecond(startTimeSec.get()).atZone(ZoneOffset.ofHours(8)).toLocalDateTime(),
                    Instant.ofEpochSecond(endTimeSec.get()).atZone(ZoneOffset.ofHours(8)).toLocalDateTime(), buffer.toString());
            buffer.setLength(0);
            extractResult.setAisTotal(totalCount);
            log.info("AIS提取【{}】结果,错误报文{}，报文总量 {},统计信息~{}", extractConfig.getSatEnName(),
                    aisDataList.size() - extractResult.getAisTotal().get(), extractResult.getAisTotal()
                    , extractResult);
            return extractResult;
        }
        log.info("{}未提取出数据", extractConfig.getSatEnName());
        return extractResult;
    }

    public static void reversalAisChar() {
        AIS_CHAR_TO_SIX_BIT.forEach((key, val) -> {
            AIS_SIX_BIT_TO_CHAR.put(val, key);
        });
    }


    public static void main(String[] args) {

        for (int code = 0; code < 28; code++) {
            AisExtractUtil.getQxAisTypeList().add(code);
        }

        AisExtractConfig extractConfig = JacksonUtil.parseObject("{\"aisEndMark\":\"7E7E\",\"gnssDate\":\"2017-01-01 08:00:00\",\"dataIdx\":14}", AisExtractConfig.class);
        extractConfig.setAisEndMark("7E7E");
        extractConfig.setGnssDate(LocalDateTimeUtil.parse("2017-01-01 08:00:00", DatePattern.NORM_DATETIME_PATTERN));
        extractConfig.setStartIdx(10);
        extractConfig.setDataIdx(14);
        System.out.println(JacksonUtil.toJsonString(extractConfig));
        String aisRootPath = "C:\\Users\\wh\\Desktop\\202205202208_202211202212\\AIS";

        BSatellite satellite = new BSatellite();
        extractConfig.putSatInfo(satellite);
        for (File file : cn.hutool.core.io.FileUtil.ls(aisRootPath)) {
            if (!file.getName().contains("YT")) {
                continue;
            }
            satellite.setCnName(file.getName());
            String hexData = ByteUtil.toHex(FileUtil.readBytes(file));
            AisExtractResult extractResult = AisExtractUtil.extAisBinMsg(hexData, extractConfig, Boolean.FALSE);

        }
    }


}
