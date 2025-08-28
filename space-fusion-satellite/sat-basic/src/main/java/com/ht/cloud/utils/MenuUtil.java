package com.ht.cloud.utils;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatSystemGlobalConstant;

public class MenuUtil {


    public static boolean isRootParent(Long parentId) {
        return ObjectUtil.isEmpty(parentId) || parentId.intValue() == SatSystemGlobalConstant.DEF_PARENT_ID;
    }

}
