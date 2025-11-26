package com.sf.suite.util;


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


    public static String toHex(float num) {
        return Integer.toHexString(Float.floatToIntBits(num));
    }

}
