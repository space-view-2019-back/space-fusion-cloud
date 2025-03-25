package com.sf.core.utils;


import cn.hutool.core.util.ObjectUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.sf.core.model.enums.RadixEnum;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigInteger;
import java.nio.ByteBuffer;

/**
 * @program: sat_manager
 * @description: 进制处理工具类
 * @author: JiachengLai
 * @create: 2020-05-27
 **/

public class HexUtil extends cn.hutool.core.util.HexUtil {
    /**
     * 一个字节用二进制表示需8个字符
     */
    public static final Integer ONE_BYTE_BIN_STR_LEN = 8;

    /**
     * 一个字节用十六进制表示需2个字符
     */
    public static final Integer ONE_BYTE_HEX_STR_LEN = 2;

    /**
     * 各进制与十进制的转换关系存储
     * 测试存满约占16.9MB内容
     */
    private static final Cache<RadixString, Integer> radixIntDecMap = Caffeine.newBuilder().maximumSize(99999).build();
    /**
     * 各进制与十进制的转换关系存储
     * 测试存满约占19.4MB内容
     */
    private static final Cache<RadixString, Long> radixLongDecMap = Caffeine.newBuilder().maximumSize(99999).build();

    /**
     * 将各进制转换为十进制
     */
    public static Integer toIntDec(String val, RadixEnum radix) {
        RadixString radixString = new RadixString(radix, val);
        Integer dec = radixIntDecMap.getIfPresent(radixString);
        if (ObjectUtil.isNotNull(dec)) {
            return dec;
        }
        int result = Integer.parseInt(val, radix.getType());
        radixIntDecMap.put(radixString, result);
        return result;
    }

    /**
     * 将各进制转换为十进制
     */
    public static Long toLongDec(String val, RadixEnum radix) {
        RadixString radixString = new RadixString(radix, val);
        Long dec = radixLongDecMap.getIfPresent(radixString);
        if (ObjectUtil.isNotNull(dec)) {
            return dec;
        }
        long result = Long.parseLong(val, radix.getType());
        radixLongDecMap.put(radixString, result);
        return result;
    }

    /**
     * hex To byte array double[].
     */
    public static double[] hexToDouble8(String hexString) {
        final double[] intArray = new double[hexString.length() >> 1];
        int index = 0;
        for (int i = 0; i < hexString.length(); i = i + 2) {
            intArray[index] = hexToInt(hexString.substring(i, i + 2));
            index++;
        }
        return intArray;
    }

    /**
     * hex To byte array byte[].
     */
    public static double[] hexToDInts(String hexString) {
        hexString = hexString.toLowerCase();
        final double[] intArray = new double[hexString.length() / 4];
        int index = 0;
        for (int i = 0; i < hexString.length(); i = i + 4) {
            intArray[intArray.length - index - 1] = hexToInt(hexString.substring(i, i + 4));
            index++;
        }
        return intArray;
    }

    public static long parseLong(String hex) {
        return Long.parseLong(hex, 16);
    }

    /**
     * 16进制字符串转2进制字符串（已优化）
     */
    public static String hex2Bin(String hex) {
        final int len = hex.length();
        final char[] binChars = new char[len << 2];

        for (int i = 0, j = 0; i < len; i++) {
            final int c = hex.charAt(i);
            switch (c) {
                case 48 -> { // '0'
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                }
                case 49 -> { // '1'
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                }
                case 50 -> { // '2'
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                }
                case 51 -> { // '3'
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                }
                case 52 -> { // '4'
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                }
                case 53 -> { // '5'
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                }
                case 54 -> { // '6'
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                }
                case 55 -> { // '7'
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                }
                case 56 -> { // '8'
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                }
                case 57 -> { // '9'
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                }
                case 65, 97 -> { // 'A', 'a'
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                }
                case 66, 98 -> { // 'B', 'b'
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                }
                case 67, 99 -> { // 'C', 'c'
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                    binChars[j++] = '0';
                }
                case 68, 100 -> { // 'D', 'd'
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                    binChars[j++] = '1';
                }
                case 69, 101 -> { // 'E', 'e'
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                    binChars[j++] = '0';
                }
                case 70, 102 -> { // 'F', 'f'
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                    binChars[j++] = '1';
                }
            }
        }
        return new String(binChars);
    }

    private static final int[] HEX_DIGITS = new int['F' + 1];

    static {
        for (int i = 0; i < 10; i++) {
            HEX_DIGITS['0' + i] = i;
        }
        for (int i = 0; i < 6; i++) {
            HEX_DIGITS['A' + i] = 10 + i;
        }
    }

    /**
     * hex To byte array byte[].（已优化）
     */
    public static byte[] hexToBytes(String hexString) {
        int length = hexString.length();
        if (length % 2 == 1) {
            hexString = "0" + hexString;
            length++;
        }
        byte[] byteArray = new byte[length / 2];
        for (int i = 0, j = 0; i < length; i += 2, j++) {
            char highChar = hexString.charAt(i);
            char lowChar = hexString.charAt(i + 1);
            int highNibble = HEX_DIGITS[highChar] << 4;
            int lowNibble = HEX_DIGITS[lowChar];
            byteArray[j] = (byte) (highNibble | lowNibble);
        }
        return byteArray;
    }

    /**
     * 2进制字符串转16进制字符串（已优化）
     */
    public static String binToHex(String bin) {
        StringBuilder sb = new StringBuilder(bin);
        int remainder = sb.length() & 3;
        int blank = (remainder != 0) ? (4 - remainder) : 0;
        for (int i = 0; i < blank; i++) {
            sb.insert(0, '0');
        }

        int binLen = sb.length();
        char[] hexChars = new char[binLen >> 2];
        int hexIndex = 0;

        for (int i = 0; i < binLen; i += 4) {
            int value = (sb.charAt(i) - '0') << 3 |
                    (sb.charAt(i + 1) - '0') << 2 |
                    (sb.charAt(i + 2) - '0') << 1 |
                    (sb.charAt(i + 3) - '0');
            hexChars[hexIndex++] = value < 10 ? (char) ('0' + value) : (char) ('A' - 10 + value);
        }

        return new String(hexChars);
    }

    /**
     * 2进制字符串转指定长度16进制字符串（已优化）
     */
    public static String binToHex(String bin, Integer targetLen) {
        return StrUtil.padPre(binToHex(bin), targetLen, '0');
    }

    /**
     * 二进制字符串转Integer
     */
    public static Integer binToInt(String bin) {
        return Integer.parseInt(bin, 2);
    }

    /**
     * 二进制字符串转Long
     */
    public static Long binToLong(String bin) {
        return Long.parseLong(bin, 2);
    }

    /**
     * 将正数转为指定长度的十六进制字符串，长度不够则前面补0
     */
    public static String toFixedLengthHexString(Number num, Integer length) {
        long numL = Long.parseLong(num.toString());
        if (numL < 0) {
            return "0";
        }
        String hexStr = Long.toHexString(numL);
        return StrUtil.padPre(hexStr.toUpperCase(), length, '0');
    }

    /**
     * 将正数转为指定长度的二进制字符串，长度不够则前面补0
     */
    public static String toFixedLengthBinString(Number num, Integer length) {
        long numL = Long.parseLong(num.toString());
        if (numL < 0) {
            return "0";
        }
        String binStr = Long.toBinaryString(numL);
        return StrUtil.padPre(binStr.toUpperCase(), length, '0');
    }

    /**
     * hex相加,返回hex
     */
    public static String addHex(String h1, String h2) {
        BigInteger bigInteger1 = new BigInteger(h1, 16);
        BigInteger bigInteger2 = new BigInteger(h2, 16);
        BigInteger add = bigInteger1.add(bigInteger2);
        return add.toString(16);
    }

    /**
     * 对二进制字符串的每一位进行取反操作
     *
     * @param binStr 要取反的二进制字符串
     * @return 取反后的二进制字符串
     */
    public static String invertBinaryString(String binStr) {
        char[] chars = binStr.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            chars[i] = (chars[i] == '0') ? '1' : '0';
        }
        return new String(chars);
    }

    /**
     * bin To byte array byte[].
     **/
    public static byte[] binToBytes(String bin) {
        int binLen = bin.length();

        /* 若传入二进制不为整字节，则补为整字节 */
        if (binLen % 8 != 0) {
            binLen = ((binLen + 7) / 8) << 3;
            bin = StrUtil.padPre(bin, binLen, '0');
        }
        /* 二进制转byte[] */
        ByteBuffer buf = ByteBuffer.allocate(binLen >> 3);
        int bitIndex = 7;
        byte curByte = 0;
        for (int i = 0; i < binLen; i++) {
            if (bin.charAt(i) == '1') {
                curByte |= (byte) (1 << bitIndex);
            }
            bitIndex--;
            if (bitIndex < 0) {
                buf.put(curByte);
                bitIndex = 7;
                curByte = 0;
            }
        }
        return buf.array();
    }

    /**
     * 高低位反转十六进制字符串
     *
     * @param hex 要反转的十六进制字符串
     * @return 反转后的十六进制字符串
     */
    public static String reverseHex(String hex) {
        char[] charArray = hex.toCharArray();
        int length = charArray.length;
        int times = length / 2;
        for (int c1i = 0; c1i < times; c1i += 2) {
            int c2i = c1i + 1;
            char c1 = charArray[c1i];
            char c2 = charArray[c2i];
            int c3i = length - c1i - 2;
            int c4i = length - c1i - 1;
            charArray[c1i] = charArray[c3i];
            charArray[c2i] = charArray[c4i];
            charArray[c3i] = c1;
            charArray[c4i] = c2;
        }
        return new String(charArray);
    }

    @Data
    @AllArgsConstructor
    public static class RadixString {
        private RadixEnum radixEnum;

        private String val;
    }

    public static String toHex(float num) {
        return Integer.toHexString(Float.floatToIntBits(num));
    }

}
