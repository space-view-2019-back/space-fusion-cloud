package com.sf.core.utils;

import cn.hutool.core.util.ObjectUtil;

public class MenuUtil {

    /**
     * 最顶层 父菜单的menuId
     */
    public static final Long DEF_PARENT_ID = 0L;

    /**
     * 分类的最大层级
     */
    public static final Integer MAX_LEVEL = 3;

    public static boolean isRootParent(Long parentId) {
        return ObjectUtil.isEmpty(parentId) || parentId.intValue() == DEF_PARENT_ID;
    }

}
