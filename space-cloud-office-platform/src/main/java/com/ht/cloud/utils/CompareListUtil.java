package com.ht.cloud.utils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class CompareListUtil {
    public static boolean compareLongListsIgnoreOrder(List<Long> list1, List<Long> list2) {
        // 处理空指针
        if (list1 == null && list2 == null) {
            return true;
        }
        if (list1 == null || list2 == null) {
            return false;
        }
        // 检查长度是否相同
        if (list1.size() != list2.size()) {
            return false;
        }

        // 创建副本避免修改原列表
        List<Long> copy1 = new ArrayList<>(list1);
        List<Long> copy2 = new ArrayList<>(list2);

        // 自定义排序：将 null 视为最小值，确保排序安全
        Comparator<Long> nullSafeComparator = Comparator.nullsFirst(Comparator.naturalOrder());
        copy1.sort(nullSafeComparator);
        copy2.sort(nullSafeComparator);

        // 比较排序后的列表
        return copy1.equals(copy2);
    }

    public static boolean compareIntegerListsIgnoreOrder(List<Integer> list1, List<Integer> list2) {
        // 处理空指针
        if (list1 == null && list2 == null) {
            return true;
        }
        if (list1 == null || list2 == null) {
            return false;
        }
        // 检查长度是否相同
        if (list1.size() != list2.size()) {
            return false;
        }

        // 创建副本避免修改原列表
        List<Integer> copy1 = new ArrayList<>(list1);
        List<Integer> copy2 = new ArrayList<>(list2);

        // 自定义排序：将 null 视为最小值，确保排序安全
        Comparator<Integer> nullSafeComparator = Comparator.nullsFirst(Comparator.naturalOrder());
        copy1.sort(nullSafeComparator);
        copy2.sort(nullSafeComparator);

        // 比较排序后的列表
        return copy1.equals(copy2);
    }


}
