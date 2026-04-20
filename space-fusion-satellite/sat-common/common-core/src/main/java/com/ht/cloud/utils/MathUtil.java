package com.ht.cloud.utils;

import cn.hutool.core.collection.CollectionUtil;
import org.apache.commons.math3.analysis.interpolation.SplineInterpolator;
import org.apache.commons.math3.analysis.polynomials.PolynomialSplineFunction;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-03-14
 **/
public class MathUtil {


    /**
     * 圆角 360
     */
    public static final double FILLETED_CORNER=  360.0;

    /**
     * 使用三次样条插值对给定的数据进行插值
     *
     * @param xData 插值点的x坐标数组
     * @param yData 插值点的y坐标数组
     * @param x     要插值的点的x坐标
     * @return 插值得到的点的y坐标
     */
    public static double splineInterpolate(List<Double> xData, List<Double> yData, double x) {
        SplineInterpolator interpolator = new SplineInterpolator();
        PolynomialSplineFunction splineFunction = interpolator.interpolate(toArray(xData), toArray(yData));
        return splineFunction.value(x);
    }

    /**
     * 将 List<Double> 转换为 double[]。
     *
     * @param doubleList Double类型的列表
     * @return 转换后的double数组
     */
    public static double[] toArray(List<Double> doubleList) {
        return doubleList.stream().mapToDouble(Double::doubleValue).toArray();
    }

    /**
     * 计算值在给定模数范围内的非负模。
     *
     * @param <T>     数值类型，必须是 Number 的子类
     * @param value   输入值
     * @param modulus 模数
     * @return 非负模结果
     */
    public static <T extends Number> double positiveMod(T value, T modulus) {
        double val = value.doubleValue();
        double mod = modulus.doubleValue();
        double result = val % mod;
        if (result < 0) {
            result += mod;
        }
        return result;
    }

    public static  double degMod(double val) {
        double result = Math.toDegrees(val) % FILLETED_CORNER;
        if (result < 0) {
            result += FILLETED_CORNER;
        }
        return result;
    }
}
