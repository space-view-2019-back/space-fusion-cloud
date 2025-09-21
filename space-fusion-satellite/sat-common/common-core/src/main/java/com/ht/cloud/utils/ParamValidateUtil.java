package com.ht.cloud.utils;

import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: 参数判读工具类
 * @author: JiachengLai
 * @create: 2021-04-23
 **/
@Slf4j
public class ParamValidateUtil {

    /**
     * 判断阈值
     *
     * @param value 判读值
     * @param min   最小值
     * @param max   最大值
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateThreshold(Number value, Number min, Number max) {
        double valueD = Double.parseDouble(value.toString());
        double minD = Double.parseDouble(min.toString());
        double maxD = Double.parseDouble(max.toString());
        return valueD >= minD && valueD <= maxD;
    }

    /**
     * 判断阈值
     *
     * @param value 判读值
     * @param min   最小值
     * @param max   最大值
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateThreshold(String value, String min, String max) {
        double valueD = Double.parseDouble(value);
        double minD = Double.parseDouble(min);
        double maxD = Double.parseDouble(max);
        return ParamValidateUtil.validateThreshold(valueD, minD, maxD);
    }

    /**
     * 判断正常值
     *
     * @param value        判读值
     * @param normalValues 正常值List
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateNormalStatus(Number value, List<? extends Number> normalValues) {
        Long valueL = Long.parseLong(value.toString());
        List<Long> valueList = normalValues.stream().map(e -> Long.parseLong(e.toString())).collect(Collectors.toList());
        return valueList.contains(valueL);
    }

    /**
     * 判断是否包含正常值
     *
     * @param value        判读值
     * @param normalValues 正常值Arr
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateNormalStatus(Number value, String[] normalValues) {
        List<Long> normalValueList = Arrays.stream(normalValues)
                .map(Long::parseLong).collect(Collectors.toList());
        return ParamValidateUtil.validateNormalStatus(value, normalValueList);
    }

    /**
     * 判断异常值
     *
     * @param value          判读值
     * @param abnormalStatus 异常值List
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateAbnormalStatus(Number value, List<? extends Number> abnormalStatus) {
        return !ParamValidateUtil.validateNormalStatus(value, abnormalStatus);
    }

    /**
     * 判断不包含异常值
     *
     * @param value          判读值
     * @param abnormalStatus 异常值Arr
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateAbnormalStatus(Number value, String[] abnormalStatus) {
        return !ParamValidateUtil.validateNormalStatus(value, abnormalStatus);
    }

    /**
     * 判断随时间不变
     *
     * @param preValue     上一值
     * @param currentValue 当前值
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateUnchanged(Number preValue, Number currentValue) {
        /* 转double消除不同类型带来的影响，例如1!=1.0 */
        double preValueD = Double.parseDouble(preValue.toString());
        double currentValueD = Double.parseDouble(currentValue.toString());
        return preValueD == currentValueD;
    }

    /**
     * 判断随时间递增
     *
     * @param preValue     上一值
     * @param currentValue 当前值
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateIncrease(Number preValue, Number currentValue) {
        double preValueD = Double.parseDouble(preValue.toString());
        double currentValueD = Double.parseDouble(currentValue.toString());
        return preValueD < currentValueD;
    }

    /**
     * 判断随时间递减
     *
     * @param preValue     上一值
     * @param currentValue 当前值
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateDecrease(Number preValue, Number currentValue) {
        double preValueD = Double.parseDouble(preValue.toString());
        double currentValueD = Double.parseDouble(currentValue.toString());
        return preValueD > currentValueD;
    }

    /**
     * 判断随时间递减
     *
     * @param preValue     上一值
     * @param currentValue 当前值
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateDecrease(String hexVal, Number preValue, Number currentValue) {
        double preValueD = Double.parseDouble(preValue.toString());
        double currentValueD = Double.parseDouble(currentValue.toString());
        if (currentValueD > preValueD) {
            return validateChange(hexVal, preValueD, currentValueD);
        }
        return preValueD > currentValueD;
    }

    /**
     * 判断值变化是否异常
     *
     * @param maskHex      参数十六进制掩码值
     * @param preValue     上一值
     * @param currentValue 当前值
     * @return true-状态异常 false-状态正常
     */
    public static Boolean validateChange(String maskHex, double preValue, double currentValue) {
        double halfValue = (getMaxValue(maskHex) + 1) / 2.0;
        return Math.abs(preValue - currentValue) >= halfValue;
    }

    /**
     * 根据参数十六进制掩码值获取参数最大值
     */
    public static Long getMaxValue(String maskHex) {
        /* 解决0x30这种情况，先转2进制再去0 */
        String binStr = Long.toBinaryString(Long.decode(maskHex.toUpperCase())).replaceAll("0", "");
        return Long.parseLong(binStr, 2);
    }

    /**
     * 判断随时间递增
     *
     * @param preValue     上一值
     * @param currentValue 当前值 ,如当前值为0，直接按true
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateIncrease(String hexVal, Number preValue, Number currentValue) {
        double preValueD = Double.parseDouble(preValue.toString());
        double currentValueD = Double.parseDouble(currentValue.toString());
        if (preValueD > currentValueD) {
            return validateChange(hexVal, preValueD, currentValueD);
        }
        return preValueD < currentValueD;
    }

    /**
     * 判断模加
     *
     * @param preValue     上一值
     * @param currentValue 当前值
     * @param addend       加数
     * @param maxNum       最大值
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateModularAddition(Number preValue, Number currentValue, Long addend, Long maxNum) {
        long preValueL = Long.parseLong(preValue.toString());
        long currentValueL = Long.parseLong(currentValue.toString());

        /* 先校验当前值是否在阈值范围内 */
        if (!ParamValidateUtil.validateThreshold(currentValueL, 0, maxNum)) {
            return false;
        }
        /* 判断值是否模加 */
        return currentValueL == CalculateUtil.circleAdd(preValueL, addend, maxNum + 1);
    }

    /**
     * 判断公式计算结果
     *
     * @param targetValue 公式计算目标值
     * @param algorithm   计算公式
     * @param range       计算结果可偏差范围，小数
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateAlgorithmicCalculation(Number targetValue, String algorithm, Double range) {
        double targetValueD = Double.parseDouble(targetValue.toString());
        Double result;
        try {
            result = AviatorUtil.executeDouble(algorithm);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
        double targetValueMax = targetValueD * (1 + range);
        double targetValueMin = targetValueD * (1 - range);
        return (result <= targetValueMax && result >= targetValueMin);
    }

    /**
     * 判断值变化是否在区间范围内
     *
     * @return true-状态正常 false-状态异常
     */
    public static Boolean validateRangeChange(Number preValue, Number currentValue, Double negativeMaxChange, Double positiveMaxChange, String maskHex) {
        double dCurrentValue = Double.parseDouble(currentValue.toString());
        double dPreValue = Double.parseDouble(preValue.toString());
        double dValue = dCurrentValue - dPreValue;

        if (dValue < 0) {
            dValue += getMaxValue(maskHex);
        }
        return dValue >= negativeMaxChange && dValue <= positiveMaxChange;
    }

    /**
     * 验证给定算法字符串的布尔结果。
     *
     * @param algorithm 要验证的算法字符串
     * @return 如果执行算法成功并返回true，返回true；否则返回false。如果发生异常，也返回false。
     */
    public static Boolean validateBoolean(String algorithm) {
        try {
            return AviatorUtil.executeBoolean(algorithm);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
