package com.sf.core.constant;

public class SfCoreSystemGlobalConstant {

    public static final String LAST_ONE = "limit 1 offset 0";
    public static final Integer TOP_LEVEL = 1;
    public static final Long ALL_SAT = 0L;

    /**
     *
     */
    //运管本地使用sat， 运管云上使用prod，其它情况不需要改动
    public static final String SAT_KEY = "sat";
    public static final String UN_SAT_KEY = "!"+SAT_KEY;

}
