package com.sf.core.utils;

// import jdk.nashorn.internal.ir.debug.ObjectSizeCalculator;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * @program: sat-manager-cloud
 * @description: 内存占用工具类
 * @author: JiachengLai
 * @create: 2023-04-26
 **/

public class RamUsageUtil {
    /**
     * 获取对象字节数（byte）
     *
     * @param obj 分析内存占用的对象
     */
    // public static long sizeOf(Object obj) {
    //     return ObjectSizeCalculator.getObjectSize(obj);
    // }

    /**
     * 将内存占用转为具有可读性的字符串
     *
     * @param obj 分析内存占用的对象
     */
    // public static String humanSizeOf(Object obj) {
    // return humanReadableUnits(sizeOf(obj));
    // }

    /**
     * 自动将字节转为合适的单位
     *
     * @param bytes 字节
     */
    public static String humanReadableUnits(long bytes) {
        return humanReadableUnits(bytes, new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ROOT)));
    }

    /**
     * 自动将字节转为合适的单位
     *
     * @param bytes 字节
     * @param df    格式化器
     */
    public static String humanReadableUnits(long bytes, DecimalFormat df) {
        if (bytes / 1073741824L > 0L) {
            return df.format((float) bytes / 1.07374182E9F) + " GB";
        } else if (bytes / 1048576L > 0L) {
            return df.format((float) bytes / 1048576.0F) + " MB";
        } else {
            return bytes / 1024L > 0L ? df.format((double) ((float) bytes / 1024.0F)) + " KB" : bytes + " bytes";
        }
    }
}
