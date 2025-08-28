package com.ht.cloud.model.enums;

import com.ht.cloud.model.bo.LoadAttributeBO;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.beans.BeanUtils;

import java.util.ArrayList;
import java.util.List;

@Getter
@AllArgsConstructor
public enum LoadPlanAttributeEnum {

    /*以下为遥感载荷任务计划执行时需要用到的参数*/
    EXPOSURE_TIME("exposure_time", "曝光时间(ms)", 4),
    MAX_EXPOSURE_TIME("max_exposure_time", "最大曝光时间(ms)", 4),
    ALTITUDE("latitude", "高度Km", 4),
    WHITE_BALANCE("white_balance", "白平衡", 4),

    /*以下为气象载荷任务新增需求需要用到的参数*/;

    private String code;
    private String desc;
    private Integer type;

    public static List<LoadAttributeBO> getEnumByType(Integer type) {
        LoadPlanAttributeEnum[] enums = LoadPlanAttributeEnum.values();
        List<LoadAttributeBO> list = new ArrayList<>();
        for (LoadPlanAttributeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                LoadAttributeBO vo = new LoadAttributeBO();
                BeanUtils.copyProperties(temp, vo);
                list.add(vo);
            }
        }
        return list;
    }

    public static LoadPlanAttributeEnum checkAttribute(String code, Integer type) {
        LoadPlanAttributeEnum[] enums = LoadPlanAttributeEnum.values();
        for (LoadPlanAttributeEnum temp : enums) {
            if (temp.getType().equals(type)
                    && temp.getCode().equals(code)) {
                return temp;
            }
        }
        return null;
    }
}
