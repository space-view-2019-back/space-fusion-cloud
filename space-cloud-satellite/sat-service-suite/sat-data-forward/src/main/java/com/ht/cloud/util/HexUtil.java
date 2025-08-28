package com.ht.cloud.util;


import cn.hutool.core.util.StrUtil;

import java.math.BigInteger;

/**
 * @program: sat_manager
 * @description: 进制处理工具类
 * @author: JiachengLai
 * @create: 2020-05-27
 **/

public class HexUtil extends cn.hutool.core.util.HexUtil {

    /**
     * hex To byte array double[].
     */
    public static double[] hexToDouble8(String hexString) {
        hexString = hexString.toLowerCase();
        final double[] intArray = new double[hexString.length() / 2];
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

    /**
     * 16进制字符串转2进制字符串
     */
    public static String hex2Bin(String hex) {
        final String[] dictionary = {
                "0000", "0001", "0010", "0011",
                "0100", "0101", "0110", "0111",
                "1000", "1001", "1010", "1011",
                "1100", "1101", "1110", "1111",
        };
        StringBuilder stringBuilder = new StringBuilder();
        for (char c : hex.toCharArray()) {
            int index;
            if (c >= 'A' && c <= 'F') {
                index = c - 55; // c - 'A' + 10
            } else if (c >= '0' && c <= '9') {
                index = c - '0';
            } else if (c >= 'a' && c <= 'f') {
                index = c - 87; // c - 'a' + 10
            } else {
                throw new RuntimeException("错误的十六进制字符：" + c);
            }
            stringBuilder.append(dictionary[index]);
        }
        return stringBuilder.toString();
    }

    /**
     * 2进制字符串转16进制字符串
     */
    public static String bin2Hex(String bin) {
        if (StrUtil.isBlank(bin)) {
            return "";
        }
        int length = (int) Math.ceil(bin.length() / 4.0);
        String hex = new BigInteger(bin, 2).toString(16);
        return StrUtil.padPre(hex.toUpperCase(), length, '0');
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
     * 十六进制字符串转double
     */
    public static Double radixStr2Double(String radixStr, int radix) {
        double sign = radixStr.charAt(0) == '0' ? 1.0 : -1.0;
        String numStr = radixStr.substring(1);
        return sign * Double.longBitsToDouble(Long.parseLong(numStr, radix));
    }

    /**
     * 十六进制字符串转float
     */
    public static Float radixStr2Float(String radixStr, int radix) {
        float sign = radixStr.charAt(0) == '0' ? 1.0f : -1.0f;
        String numStr = radixStr.substring(1);
        return sign * Float.intBitsToFloat(Integer.parseInt(numStr, radix));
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
     * 二进制字符串按位取反
     */
    public static String reverseBit(String binStr) {
        char[] charArray = binStr.toCharArray();
        char[] temp = {'1', '0'};

        for (int i = 0, len = binStr.length(); i < len; i++) {
            charArray[i] = temp[(int) charArray[i] - (int) '0'];
        }
        return new String(charArray);
    }

    /**
     * byte[] to hex string
     */
    public static String bytesToHex(byte... bytes) {
        final char[] hexDigits = {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'};
        int bytesLen = bytes.length;
        char[] chars = new char[bytesLen << 1];
        for (int i = 0; i < bytesLen; i++) {
            int b = bytes[i];
            int index = i << 1;
            chars[index] = hexDigits[(b >> 4) & 0xF];
            chars[index + 1] = hexDigits[b & 0xF];
        }
        return new String(chars);
    }

    /**
     * byte[] to fixed length hex string
     */
    public static String bytesToHex(byte[] bytes, int length) {
        return StrUtil.padPre(bytesToHex(bytes), length, '0');
    }

    /**
     * byte[] to Bin String
     */
    public static String bytesToBin(byte[] byteArray) {
        return StrUtil.padPre(new BigInteger(1, byteArray).toString(2), byteArray.length << 3, "0");
    }

    /**
     * bin To byte array byte[].
     **/
    public static byte[] binToBytes(String bin) {
        int binLen = bin.length();
        if (binLen % 8 != 0) {
            throw new RuntimeException("传入的二进制字符串长度不为整字节数！");
        }
        byte[] b = new byte[binLen >> 3];
        for (int i = 0; i < b.length; i++) {
            b[i] = Long.valueOf(StrUtil.subWithLength(bin, i << 3, 8), 2).byteValue();
        }
        return b;
    }

    /**
     * hex To byte array byte[].
     */
    public static byte[] hexToBytes(String hexString) {
        hexString = hexString.toLowerCase();
        final byte[] byteArray = new byte[hexString.length() >> 1];
        int index = 0;
        for (int i = 0; i < hexString.length(); i++) {
            if (index > hexString.length() - 1) {
                return byteArray;
            }
            byte highDit = (byte) (Character.digit(hexString.charAt(index), 16) & 0xFF);
            byte lowDit = (byte) (Character.digit(hexString.charAt(index + 1), 16) & 0xFF);
            byteArray[i] = (byte) (highDit << 4 | lowDit);
            index += 2;
        }
        return byteArray;
    }

    /**
     * 十六进制转倒叙byte数组
     */
    public static byte[] hexToFlipBytes(String hexString) {
        hexString = hexString.toLowerCase();
        int index = 0, byteLength = hexString.length() >> 1;
        final byte[] byteArray = new byte[byteLength];
        for (int i = 0; i < hexString.length(); i++) {
            if (index > hexString.length() - 1) {
                return byteArray;
            }
            byte highDit = (byte) (Character.digit(hexString.charAt(index), 16) & 0xFF);
            byte lowDit = (byte) (Character.digit(hexString.charAt(index + 1), 16) & 0xFF);
            byteArray[byteLength - i - 1] = (byte) (highDit << 4 | lowDit);
            index += 2;
        }
        return byteArray;
    }

    /**
     * hex To byte array byte[].
     */
    public static int[] hexToInts(String hexString) {
        hexString = hexString.toLowerCase();
        final int[] intArray = new int[hexString.length() / 4];
        int index = 0;
        for (int i = 0; i < hexString.length(); i = i + 4) {
            intArray[index] = hexToInt(hexString.substring(i, i + 4));
            index++;
        }
        return intArray;
    }

    /**
     * 获取补码
     */
    public static String getComplementBinStr(boolean isNegative, String binStr, int dataLen) {
        if (isNegative) {
            int data = Integer.parseInt(binStr, 2);
            data = ~data;// 按位取反
            binStr = Integer.toBinaryString(data);
            binStr = binStr.substring(binStr.length() - dataLen);
            binStr = HexUtil.toFixedLengthBinString((long) Integer.parseInt(binStr, 2) + 1, dataLen + 1);// 加1

            binStr = '1' + (binStr.charAt(0) == '0' ? binStr.substring(1) : binStr);
        }
        return binStr;
    }

    /**
     * 十六进制转ASCII码
     */
    public static String asciiHexToStr(String hex) {
        StringBuilder sb = new StringBuilder();

        // 49204c6f7665204a617661 split into two characters 49, 20, 4c...
        for (int i = 0; i < hex.length() - 1; i += 2) {
            // grab the hex in pairs
            String output = hex.substring(i, (i + 2));
            // convert hex to decimal
            int decimal = Integer.parseInt(output, 16);
            // convert the decimal to Character
            /* 这里不能转为String*/
            sb.append((char) decimal);
        }
        /* hexStr转为long再转为hex */
        String result = sb.toString();
        result = result.replaceAll("[\u0000]", "0");
        return result;
    }

    /**
     * 高低位反转
     *
     * @param hex 十六进制字符串
     * @return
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
}
