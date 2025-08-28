package com.ht.cloud.utils;


import com.sf.core.model.enums.RadixEnum;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

/**
 * @program: sat_manager
 * @description: 计算工具类
 * @author: JiachengLai
 * @create: 2020-05-22
 **/

@Slf4j
public class CalculateUtil {
    /**
     * 字符串多字节异或（已优化）
     * HexUtil
     *
     * @param v1          异或内容1（要求 v1字节数 >= v2字节数）
     * @param radix1      异或内容1进制（仅支持2进制与16进制）
     * @param v2          异或内容2
     * @param radix2      异或内容2进制（仅支持2进制与16进制）
     * @param resultRadix 结果进制（仅支持2进制与16进制）
     */
    public static String xor(String v1, RadixEnum radix1, String v2, RadixEnum radix2, RadixEnum resultRadix) {
        /* 计算v1字节数 */
        final int v1OneByteStrLen = radix1 == RadixEnum.HEX ? HexUtil.ONE_BYTE_HEX_STR_LEN : HexUtil.ONE_BYTE_BIN_STR_LEN;
        final int v1Len = v1.length();
        final int v1ByteNum = v1Len / v1OneByteStrLen;
        /* v2拆分成单字节 */
        final int v2OneByteStrLen = radix2 == RadixEnum.HEX ? HexUtil.ONE_BYTE_HEX_STR_LEN : HexUtil.ONE_BYTE_BIN_STR_LEN;
        String[] v2ByteArr = StrUtil.splitByFixLength(v2, v2OneByteStrLen).toArray(new String[]{});
        final int v2ByteNum = v2ByteArr.length;

        int index = 0;
        StringBuilder result = new StringBuilder(v1ByteNum * (resultRadix == RadixEnum.HEX ? HexUtil.ONE_BYTE_HEX_STR_LEN : HexUtil.ONE_BYTE_BIN_STR_LEN));
        for (int i = 0; i < v1Len; i = index) {
            // 第二层循环故意写成fori以提高性能
            for (int j = 0; j < v2ByteNum; j++) {
                i = index;
                index += v1OneByteStrLen;
                if (i >= v1Len) {
                    break;
                }
                result.append(CacheUtil.getSingleByteXorResult(v1.substring(i, index), v2ByteArr[j], resultRadix.getType()));
            }
        }

        return result.toString();
    }

    /**
     * 计算累加校验和（获取双字节异或结果）
     *
     * @param hexData 计算内容，十六进制
     */
    public static String getXorSumForHex(String hexData) {
        int totalSingle = 0;
        int len = hexData.length();
        int index = 0;
        while (index < len) {
            // 双字节累加
            String s1 = hexData.substring(index, index + 4);
            totalSingle = totalSingle ^ Integer.parseInt(s1, 16);
            index += 4;
        }

        /* 取低2字节 */
        int mod = totalSingle & 0xFFFF;

        return HexUtil.toFixedLengthHexString(mod, 4);
    }

    /**
     * 计算累加校验和
     *
     * @param hexData 计算内容，十六进制
     */
    public static String getSumForHex(String hexData) {
        int len = hexData.length();

        int index = 0;
        int total = 0;
        while (index < len) {
            // 按字节累加
            String s = hexData.substring(index, index + 2);
            total += Integer.parseInt(s, 16);
            index += 2;
        }

        /*取低1字节*/
        int mod = total & 0xFF;
        return HexUtil.toFixedLengthHexString(mod, 2);
    }

    /**
     * 根据2对xy求解出y=kx+b中的k和b
     */
    public static double[] getConstantsFromLinearEquation(double x1, double y1, double x2, double y2) {
        double k = (y1 - y2) / (x1 - x2);
        double b = y1 - k * x1;
        return new double[]{k, b};
    }

    /**
     * 循环add (eg: 加数15,被加数1,进位值16,计算结果则为0)
     *
     * @param addend    加数
     * @param augend    被加数
     * @param circleNum 进位值
     */
    public static long circleAdd(long addend, long augend, long circleNum) {
        return (addend + augend) % circleNum;
    }
}
