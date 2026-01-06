package com.ht.cloud.constant;

import java.util.Arrays;
import java.util.List;

public class SatSystemGlobalConstant {
    /**
     * 系统标签
     */
    public static final String SYSTEM_TAG = "SatManager";

    /**
     * 最顶层 父菜单的menuId
     */
    public static final Long DEF_PARENT_ID = 0L;

    public static final String COMMA = ",";

    public static final String COMMA_FMT = ",%s,";

    /* 卫星入境提前多久提示(min) */
    public static final Integer MIN_AHEAD_OF_SCHEDULE = 10;

    /* Quartz Delay Time(s) */
    public static final Integer QUARTZ_START_DELAY_TIME = 10;

    public static final Long SYS_SATELLITE_ID = 999L;
    public static final Long RAAN_ERROR_SATELLITE_ID = 998L;
    public static final Long SYS_USER_ID = 0l;

    public static final String SELECT_PARAM_ID_FMT = "P_%s_%s_%s";

    public static final String SELECT_RESOURCE_ID_FMT = "P_%s_%s";

    public static final String SELECT_ID_START = "P";

    public static final String SAT = "SAT";

    public static final String SQL_LIKE_ONE = "\"%s\"";

    public static final String LIVE = "LIVE";

    public static final String LAST_ONE = "limit 1 offset 0";

    public static final String LAST_50 = "limit 50";

    public static final String LAST_100 = "limit 100 offset 0";

    public static final String LAST_1000 = "limit 1000 offset 0";

    public static final String LAST_FMT = "limit %s offset %s";

    public static final String ONE = "1";
    public static final String AIS_BUCKET_NAME = "qxsj-plat-ais";
    public static String GEO_JSON_POINT = "POINT(%s %s)";

    public static String PROJECT_GROUP_CHIEF_DESIGNER = "主任设计师";
    public static String SAT_USER = "公司内部";
    public static String OMD_TEAM = "运管组";
    public static String WEB_PAGE_ACCESS = "页面访问";

    public static final List<String> IMAGE_LIST = Arrays.asList("jpg", "JPG", "png", "PNG");
    public static final String OBS_IMAGE_PATH = "sat-manager/image-data/";
    public static final String OBS_BUCKET_COMMON_ASSETS = "qx-common-assets";


    public static final Long TEMP_FRAME_PRO_ID = 99L;

}
