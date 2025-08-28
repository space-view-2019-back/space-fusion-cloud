package com.ht.cloud.utils;

import cn.hutool.core.util.StrUtil;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * @program: sat-manager-cloud
 * @description: Byte处理类
 * @author: JiachengLai
 * @create: 2021-04-12
 **/

public class ByteUtil {
    /**
     * 克隆一个Byte数组
     *
     * @param bytes 被克隆的byte[]
     */
    public static byte[] clone(byte[] bytes) {
        return Arrays.copyOf(bytes, bytes.length);
    }

    /**
     * 从Byte[]中获取Bits的二进制字符串形式
     */
    public static String getBits(byte[] bytes, int bitOffset, int bitLength) {
        int byteStart = bitOffset >> 3;
        int byteEnd = (int) Math.ceil((bitOffset + bitLength) / 8.0);
        byte[] subBytes = ByteUtil.sub(bytes, byteStart, byteEnd);
        int bitStart = bitOffset % 8;
        int bitEnd = bitStart + bitLength;
        return ByteUtil.toBin(subBytes).substring(bitStart, bitEnd);
    }

    /**
     * 将byte[]转为int，要求byte[]字节数小于等于4字节
     *
     * @param bytes 待转换的byte[]
     */
    public static int toInt(byte[] bytes) {
        int result = 0;
        for (int i = 0, len = bytes.length; i < len; i++) {
            result |= (bytes[i] & 0xFF) << ((bytes.length - 1 - i) << 3);
        }
        return result;
    }

    /**
     * 将byte[]转为long，要求byte[]字节数小于等于8字节
     *
     * @param bytes 待转换的byte[]
     */
    public static long toLong(byte[] bytes) {
        long result = 0;
        for (int i = 0, len = bytes.length; i < len; i++) {
            result |= (bytes[i] & 0xFFL) << ((bytes.length - 1 - i) << 3);
        }
        return result;
    }

    /**
     * 将给定的byte数组转换为float类型。
     *
     * @param bytes 要转换的byte数组，长度必须为4（一个float的字节长度）
     * @return 转换后的float值
     */
    public static float toFloat(byte[] bytes) {
        if (bytes.length != 4) {
            throw new IllegalArgumentException("Byte array length must be 4");
        }

        int intBits = ((bytes[0] & 0xFF) << 24) |
                ((bytes[1] & 0xFF) << 16) |
                ((bytes[2] & 0xFF) << 8) |
                (bytes[3] & 0xFF);

        return Float.intBitsToFloat(intBits);
    }

    /**
     * 将给定的8字节byte数组转换为double类型。
     *
     * @param bytes 要转换的byte数组，长度必须为8（一个double的字节长度）
     * @return 转换后的double值
     */
    public static double toDouble(byte[] bytes) {
        if (bytes.length != 8) {
            throw new IllegalArgumentException("Byte array length must be 8");
        }

        long longBits = ((long) bytes[0] & 0xFF) << 56 |
                ((long) bytes[1] & 0xFF) << 48 |
                ((long) bytes[2] & 0xFF) << 40 |
                ((long) bytes[3] & 0xFF) << 32 |
                ((long) bytes[4] & 0xFF) << 24 |
                ((long) bytes[5] & 0xFF) << 16 |
                ((long) bytes[6] & 0xFF) << 8 |
                (long) bytes[7] & 0xFF;

        return Double.longBitsToDouble(longBits);
    }

    /**
     * 将字节数组转换为对应的 ASCII 字符串
     *
     * @param bytes 字节数组
     * @return 转换后的 ASCII 字符串
     */
    public static String toASCII(byte[] bytes) {
        int bytesLen = bytes.length;
        char[] charArray = new char[bytesLen]; // Preallocate memory

        for (int i = 0; i < bytesLen; i++) {
            int decimal = bytes[i] & 0xFF; // Convert signed byte to unsigned int
            charArray[i] = (decimal == 0) ? '0' : (char) decimal;
        }

        return new String(charArray); // Convert char array to string
    }


    /**
     * 基于KMP算法的byte[]匹配
     *
     * @param source 被搜寻的数据
     * @param target 模式数据
     */
    public static int indexOf(byte[] source, byte[] target) {
        int[] prefixTable = new int[target.length];
        int length = 0;
        int i = 1;

        // 计算前缀表
        while (i < target.length) {
            if (target[i] == target[length]) {
                length++;
                prefixTable[i] = length;
                i++;
            } else {
                if (length > 0) {
                    length = prefixTable[length - 1];
                } else {
                    prefixTable[i] = 0;
                    i++;
                }
            }
        }

        int sourceIndex = 0;
        int targetIndex = 0;

        while (sourceIndex < source.length) {
            if (target[targetIndex] == source[sourceIndex]) {
                sourceIndex++;
                targetIndex++;

                if (targetIndex == target.length) {
                    return sourceIndex - targetIndex; // 返回匹配位置的起始索引
                }
            } else if (targetIndex > 0) {
                targetIndex = prefixTable[targetIndex - 1];
            } else {
                sourceIndex++;
            }
        }

        return -1; // 返回-1表示未找到
    }

    /**
     * 合并两个byte[]
     *
     * @param a 数组1
     * @param b 数组2
     */
    public static byte[] concat(byte[] a, byte[] b) {
        int lengthA = a.length;
        int lengthB = b.length;
        byte[] result = new byte[lengthA + lengthB];

        System.arraycopy(a, 0, result, 0, lengthA);
        System.arraycopy(b, 0, result, lengthA, lengthB);

        return result;
    }

    /**
     * 合并多个byte[]
     *
     * @param arrays 待合并的byte[]
     */
    public static byte[] concat(byte[]... arrays) {
        // 计算所有数组的总长度
        int totalLength = 0;
        for (byte[] array : arrays) {
            totalLength += array.length;
        }

        // 将每个数组拼接到结果数组中
        byte[] result = new byte[totalLength];
        int currentPosition = 0;
        for (byte[] array : arrays) {
            int arrayLength = array.length;
            System.arraycopy(array, 0, result, currentPosition, arrayLength);
            currentPosition += arrayLength;
        }
        return result;
    }

    /**
     * Byte[]根据位置截取
     *
     * @param bytes      byte[]
     * @param startIndex 起始位置
     * @param endIndex   结束长度
     */
    public static byte[] sub(byte[] bytes, int startIndex, int endIndex) {
        return Arrays.copyOfRange(bytes, startIndex, endIndex);
    }

    /**
     * byte[]根据长度截取
     *
     * @param bytes      byte[]
     * @param startIndex 起始位置
     * @param length     截取长度
     */
    public static byte[] subByLength(byte[] bytes, int startIndex, int length) {
        byte[] result = new byte[length];
        System.arraycopy(bytes, startIndex, result, 0, length);
        return result;
    }

    /**
     * 检查给定的byte数组中的所有元素是否都与指定的值相等。
     *
     * @param byteArray 要检查的byte数组
     * @param value     指定的值，用于比较是否与数组中的所有元素相等
     * @return 如果数组中的所有元素都等于指定的值，返回true；否则返回false
     */
    public static boolean isAllBytesEqual(byte[] byteArray, byte value) {
        for (byte b : byteArray) {
            if (b != value) {
                return false;
            }
        }
        return true;
    }

    /**
     * 将字节数组转换为十六进制字符串。
     *
     * @param bytes 要转换的字节数组
     * @return 转换后的十六进制字符串
     */
    public static String toHex(byte[] bytes) {
        final char[] hexDigits = {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'};
        int bytesLen = bytes.length;
        char[] chars = new char[bytesLen << 1];
        // 遍历字节数组
        for (int i = 0; i < bytesLen; i++) {
            int b = bytes[i];
            int index = i << 1;
            // 获取字节的高四位和低四位的值，并映射到对应的十六进制字符
            chars[index] = hexDigits[(b >> 4) & 0xF];
            chars[index + 1] = hexDigits[b & 0xF];
        }
        // 将字符数组转换为字符串并返回
        return new String(chars);
    }


    /**
     * byte[] to Bin String
     */
    public static String toBin(byte[] byteArray) {
        return StrUtil.padPre(new BigInteger(1, byteArray).toString(2), byteArray.length << 3, "0");
    }

    /**
     * 将byte数组中的每个元素向右移位指定的位数。支持任意正数移位。
     *
     * @param byteArray 要移位的byte数组
     * @param shift     向右移位的位数
     * @return 移位后的byte数组
     */
    public static byte[] shiftRight(byte[] byteArray, int shift) {
        // 无需右移直接返回
        if (shift == 0) {
            return byteArray;
        }

        // 将字节数组转换为一个大整数
        BigInteger bigInt = new BigInteger(1, byteArray);

        // 应用位移
        bigInt = bigInt.shiftRight(shift);

        // 将结果转换回字节数组
        byte[] shifted = bigInt.toByteArray();

        // 确保数组大小始终一致
        if (shifted.length > byteArray.length) {
            // 处理可能的前导零字节
            return Arrays.copyOfRange(shifted, 1, shifted.length);
        } else if (shifted.length < byteArray.length) {
            byte[] result = new byte[byteArray.length];
            System.arraycopy(shifted, 0, result, byteArray.length - shifted.length, shifted.length);
            return result;
        }

        return shifted;
    }

    /**
     * 将long转换为byte数组。
     *
     * @param value 要转换的long值
     * @return 包含long值的byte数组
     */
    public static byte[] toBytes(long value) {
        ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES);
        buffer.putLong(value);
        return buffer.array();
    }
}
