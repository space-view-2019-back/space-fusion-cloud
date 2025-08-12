package com.wfms.constant;

import java.util.Arrays;
import java.util.List;

public class SystemGlobalConstant {

    public static final String LAST_ONE = "limit 1 offset 0";

    public static final String GEOM_POINT = "{\"type\":\"Point\",\"coordinates\":[%s,%s]}";

    public static final String ST_POINT = "POINT(%s %s)";
    public static final String MODEL_PROJECT = "型号项目";
    public static final String UNKNOWN = "未知";
    public static final String UN_ASSIGN = "未分配";

    public static final List<Double> IAQI_PARAM = Arrays.asList(0.0, 50.0, 100.0, 150.0, 200.0, 300.0, 400.0, 500.0);

    public static final List<String> IMAGE_LIST = Arrays.asList("jpg", "JPG", "png", "PNG");

    /**
     * 用户多次
     */
    public static final int user_lock_time = 10;

    /**
     * 工作分类的最大层级
     */
    public static final Integer MAX_LEVEL = 3;
    /**
     * 默认主ID
     */
    public static final Long DEF_PARENT_ID = 1L;
    public static final String EMPTY_DATA = "--";
}
