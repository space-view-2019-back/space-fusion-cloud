package com.sf.schedule.utils;

import cn.hutool.core.util.ObjectUtil;

public class MenuUtil {

    /**
     * 最顶层 父菜单的menuId
     */
    public static final Long DEF_PARENT_ID = 0L;

    public static boolean isRootParent(Long parentId) {
        return ObjectUtil.isEmpty(parentId) || parentId.intValue() == DEF_PARENT_ID;
    }

}
