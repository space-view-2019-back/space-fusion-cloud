package com.ht.cloud.util;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.plan.EqualPlanBO;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.model.enums.ProcessTypeEnum;
import com.sf.core.utils.FileUtil;

import java.util.ArrayList;
import java.util.List;

public class ServiceUtil {

    public static final   Integer TEMPLATE_GROUP_TYPE = 3;
    public static Integer getTemplateType(PlanTypeEnum planType, ProcessTypeEnum processType) {
        return Integer.valueOf(String.format("%s%s%s", TEMPLATE_GROUP_TYPE, planType.getTemplateType(), processType.getTemplateSubType()));
    }

    public  static List<EqualPlanBO> equalPlan(List<EqualPlanBO> src,List<EqualPlanBO> tar){
        List<EqualPlanBO> list = new ArrayList<>();
        for (int idx = 0; idx < src.size(); idx++) {
            EqualPlanBO srcBo = src.get(idx),tarBo = tar.get(idx);
            if(ObjectUtil.notEqual(srcBo.getVal(),tarBo.getVal())){
                list.add(srcBo);
            }
        }
        return list;

    }
//    public static void main(String[] args) {
//
//        String path = "]#000209";
//
//        FileUtil.readLines()
//
//
//    }
}
