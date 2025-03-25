package com.sf.core.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 数组工具类
 * @author: JiachengLai
 * @create: 2021-09-15
 **/

public class ArrayUtil extends cn.hutool.core.util.ArrayUtil {
    /**
     * 二维数组拷贝
     */
    public static void copy(Object[][] sourceArr, Object[][] destArr) {
        for (int i = 0, len = sourceArr.length; i < len; i++) {
            System.arraycopy(sourceArr[i], 0, destArr[i], 0, sourceArr[i].length);
        }
    }

    /**
     * 二维数组拷贝
     */
    public static void copy(double[][] sourceArr, double[][] destArr) {
        for (int i = 0, len = sourceArr.length; i < len; i++) {
            System.arraycopy(sourceArr[i], 0, destArr[i], 0, sourceArr[i].length);
        }
    }

    /**
     * 计算值连续区间
     * [1, 2, 3, 4, 8, 9, 10, 15] => [[1,4],[8,10],15]
     *
     * @param nums 从大到小排序的整型数组
     */
    public static List<String> getContinuousRange(Integer[] nums) {
        List<String> list = new ArrayList<>();
        if (nums.length == 0) {
            return list;
        }
        int start = 0, end = 0;
        for (int i = 1; i < nums.length; i++) {
            if (nums[end + 1] - nums[end] != 1) {
                insertToRangeList(nums, start, end, list);
                start = end + 1;
                end = end + 1;
            } else {
                end++;
            }
        }
        insertToRangeList(nums, start, end, list);
        return list;
    }

    private static void insertToRangeList(Integer[] nums, int start, int end, List<String> list) {
        String str;
        if (start == end) {
            str = nums[start] + "";
        } else {
            str = String.format("[%s,%s]", nums[start], nums[end]);
        }
        list.add(str);
    }
}
