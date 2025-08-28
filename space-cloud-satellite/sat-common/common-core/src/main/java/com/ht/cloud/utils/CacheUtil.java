package com.ht.cloud.utils;

import com.sf.core.utils.HexUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @program: sat-manager-cloud
 * @description: 缓存工具类
 * @author: JiachengLai
 * @create: 2022-07-20
 **/
@Slf4j
public class CacheUtil {

    /**
     * 单字节异或结果记录
     * key-SingleByteXorConfig
     * value-single byte xor bin result
     */
    private static Map<SingleByteXorConfig, String> singleByteXorResultMap;

    public static Map<String, String> doubleByteXor09D7ResultMap;

    static {
        initSingleByteXorResultMap();
        initDoubleByteXor09D7ResultMap();
    }

    /**
     * 初始化单字节异或结果记录Map
     */
    public static void initSingleByteXorResultMap() {
        singleByteXorResultMap = new HashMap<>();
        for (int i = 0; i <= 255; i++) {
            String byteHex1 = HexUtil.toFixedLengthHexString(i, 2);
            String byteBin1 = HexUtil.toFixedLengthBinString(i, 8);
            for (int j = 0; j <= 255; j++) {
                String byteHex2 = HexUtil.toFixedLengthHexString(j, 2);
                String byteBin2 = HexUtil.toFixedLengthBinString(j, 8);
                String binResult = HexUtil.toFixedLengthBinString(Long.parseLong(byteHex1, 16) ^ Long.parseLong(byteHex2, 16), 8);
                String hexResult = HexUtil.binToHex(binResult);
                singleByteXorResultMap.put(new SingleByteXorConfig(byteBin1, byteBin2, 2), binResult);
                singleByteXorResultMap.put(new SingleByteXorConfig(byteBin1, byteHex2, 2), binResult);
                singleByteXorResultMap.put(new SingleByteXorConfig(byteHex1, byteBin2, 2), binResult);
                singleByteXorResultMap.put(new SingleByteXorConfig(byteHex1, byteHex2, 2), binResult);
                singleByteXorResultMap.put(new SingleByteXorConfig(byteBin1, byteBin2, 16), hexResult);
                singleByteXorResultMap.put(new SingleByteXorConfig(byteBin1, byteHex2, 16), hexResult);
                singleByteXorResultMap.put(new SingleByteXorConfig(byteHex1, byteBin2, 16), hexResult);
                singleByteXorResultMap.put(new SingleByteXorConfig(byteHex1, byteHex2, 16), hexResult);
            }
        }
    }

    public static void initDoubleByteXor09D7ResultMap() {
        doubleByteXor09D7ResultMap = new ConcurrentHashMap<>();
        long xorKeyDec = Long.parseLong("09D7", 16);
        for (int i = 0; i <= 65535; i++) {
            String byteBin1 = HexUtil.toFixedLengthHexString(i, 4);
            String hexResult = HexUtil.toFixedLengthHexString(i ^ xorKeyDec, 4);
            doubleByteXor09D7ResultMap.put(byteBin1, hexResult);
        }
    }

    /**
     * 获取单字节异或结果
     *
     * @param byte1 字节1（bin/hex）
     * @param byte2 字节2（bin/hex）
     */
    public static String getSingleByteXorResult(String byte1, String byte2, Integer resultRadix) {
        return singleByteXorResultMap.get(new SingleByteXorConfig(byte1, byte2, resultRadix));
    }

    @Data
    @AllArgsConstructor
    public static class SingleByteXorConfig {
        /**
         * 字节1（bin/hex）
         */
        private String byte1;

        /**
         * 字节2（bin/hex）
         */
        private String byte2;

        /**
         * 异或结果进制（2/16）
         */
        private Integer resultRadix;
    }
}
