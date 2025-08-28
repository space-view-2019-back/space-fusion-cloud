package com.ht.cloud.utils;

/**
 * @program: sat-manager-cloud
 * @description: 累加和工具类
 * @author: JiachengLai
 * @create: 2023-08-26
 **/
public class ChecksumUtil {
    /**
     * 计算16位双字节累加和（Checksum），结果取低2字节。
     * 此方法适用于以16位（2字节）为单位的校验操作
     *
     * @param data 要计算累加和的字节数组。数组长度应为偶数，
     *             如果为奇数可能会导致数组越界异常。
     * @return 累加和的低16位结果（unsigned long）。
     * 返回值范围为 [0x0000, 0xFFFF]。
     */
    public static long calculateWord16Checksum(byte[] data) {
        int sum = 0;
        final int length = data.length;

        // 双字节累加
        for (int i = 0; i < length; i += 2) {
            sum += (((data[i] & 0xFF) << 8) | (data[i + 1] & 0xFF));
        }

        // 返回低16位结果
        return sum & 0xFFFFL;
    }

    /**
     * 计算单字节累加校验和（Checksum），结果取低16位。
     * 适用于以字节为单位的校验操作。
     *
     * @param data 要计算累加和的字节数组。可以为任意长度。
     * @return 累加和的低16位结果（unsigned long）。
     * 返回值范围为 [0x0000, 0xFFFF]。
     */
    public static long calculateByteChecksum(byte[] data) {
        long checksum = 0;

        // 按字节累加
        for (int i = 0; i < data.length; i++) {
            checksum += (data[i] & 0xFF);
        }

        // 返回低16位结果
        return checksum & 0xFFFFL;
    }
}
