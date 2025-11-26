package com.ht.cloud.utils;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * @program: sat-manager-cloud-dev
 * @description: 字节数组异或处理工具类
 * @author: JiachengLai
 * @create: 2024-12-03
 **/
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ByteXorUtil {

    /**
     * 异或处理表，按 0x09 进行计算
     */
    private static final char[] XOR_09_TABLE = new char[256];

    /**
     * 异或处理表，按 0xD7 进行计算
     */
    private static final char[] XOR_D7_TABLE = new char[256];

    // 静态块初始化异或表
    static {
        for (int i = 0; i <= 0xFF; i++) {
            XOR_09_TABLE[i] = (char) (i ^ 0x09);
            XOR_D7_TABLE[i] = (char) (i ^ 0xD7);
        }
    }

    /**
     * 对字节数组进行按 0x09 和 0xD7 的交替异或操作。
     *
     * @param val 输入字节数组
     * @return 异或处理后的字节数组
     */
    public static byte[] xorFor09D7(byte[] val) {
        final int len = val.length;

        // 结果数组初始化
        byte[] result = new byte[len];
        int i = 0;

        // 4 字节一组处理，优化性能
        for (; i < len - 3; i += 4) {
            result[i] = (byte) XOR_09_TABLE[val[i] & 0xFF];
            result[i + 1] = (byte) XOR_D7_TABLE[val[i + 1] & 0xFF];
            result[i + 2] = (byte) XOR_09_TABLE[val[i + 2] & 0xFF];
            result[i + 3] = (byte) XOR_D7_TABLE[val[i + 3] & 0xFF];
        }

        // 处理剩余字节
        for (; i < len; i++) {
            result[i] = (byte) ((i & 1) == 0 ?
                    XOR_09_TABLE[val[i] & 0xFF] : XOR_D7_TABLE[val[i] & 0xFF]);
        }
        return result;
    }

    public static long calculateBdsSignChecksum(byte[] data) {
        long sum = 0;
        for (int i = 0; i < data.length; i++) {
            sum += (data[i] & 0xFF);
        }
        return sum & 0xFFL; // 取低2字节
    }

}
