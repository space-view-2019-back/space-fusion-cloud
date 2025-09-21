package com.ht.cloud.util;

import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.model.enums.ProcessTypeEnum;

public class ServiceUtil {
    public static final   Integer TEMPLATE_GROUP_TYPE = 3;
    public static Integer getTemplateType(PlanTypeEnum planType, ProcessTypeEnum processType) {
        return Integer.valueOf(String.format("%s%s%s", TEMPLATE_GROUP_TYPE, planType.getTemplateType(), processType.getTemplateSubType()));
    }

}
