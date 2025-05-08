package com.ht.cloud.constant;

import java.time.DayOfWeek;
import java.util.HashMap;
import java.util.Map;

public class DateMappedConstant {
    // 星期映射（DayOfWeek 到中文）
    public static final Map<DayOfWeek, String> DAY_OF_WEEK_MAP = new HashMap<>();
    static {
        DAY_OF_WEEK_MAP.put(DayOfWeek.MONDAY, "周一");
        DAY_OF_WEEK_MAP.put(DayOfWeek.TUESDAY, "周二");
        DAY_OF_WEEK_MAP.put(DayOfWeek.WEDNESDAY, "周三");
        DAY_OF_WEEK_MAP.put(DayOfWeek.THURSDAY, "周四");
        DAY_OF_WEEK_MAP.put(DayOfWeek.FRIDAY, "周五");
        DAY_OF_WEEK_MAP.put(DayOfWeek.SATURDAY, "周六");
        DAY_OF_WEEK_MAP.put(DayOfWeek.SUNDAY, "周日");
    }


}
