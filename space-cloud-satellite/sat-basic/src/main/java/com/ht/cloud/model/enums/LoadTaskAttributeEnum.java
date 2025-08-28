package com.ht.cloud.model.enums;

import com.ht.cloud.model.bo.LoadAttributeBO;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.beans.BeanUtils;

import java.util.ArrayList;
import java.util.List;

@Getter
@AllArgsConstructor
public enum LoadTaskAttributeEnum {

    /*以下为遥感载荷任务新增需求需要用到的参数*/
    ADDRESS("address", "地点", "", 4),
    LONGITUDE("longitude", "经度（°）", "", 4),
    LATITUDE("latitude", "纬度（°）", "", 4),
    SWAY("sway", "侧摆要求(<=°)", "30", 4),
    MODEL("model", "模式", "推帧", 4), // 推帧,凝视视频,凝视图像不下传
    ALTITUDE("latitude", "凝视点高度Km", "30", 4),
    USER_NUM("user_num", "用户配置", "2", 4),
    MAX_EXPOSURE_TIME("max_exposure_time", "最大曝光时间(ms)", "1", 4),
    CREATE_IMAGE_TIME("create_image_time", "成像计划成像时间(s)", "80", 4),
    COMPRESS_RATIO("compress_ratio", "压缩比", "2:1", 4),

    /*以下为气象载荷任务新增需求需要用到的参数*/;

    private String code;
    private String desc;
    private String defatult;
    private Integer type;

    public static List<LoadAttributeBO> getEnumByType(Integer type) {
        LoadTaskAttributeEnum[] enums = LoadTaskAttributeEnum.values();
        List<LoadAttributeBO> list = new ArrayList<>();
        for (LoadTaskAttributeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                LoadAttributeBO vo = new LoadAttributeBO();
                BeanUtils.copyProperties(temp, vo);
                vo.setValue(temp.getDefatult());
                list.add(vo);
            }
        }
        return list;
    }


    public static LoadTaskAttributeEnum checkAttribute(String code, Integer type) {
        LoadTaskAttributeEnum[] enums = LoadTaskAttributeEnum.values();
        for (LoadTaskAttributeEnum temp : enums) {
            if (temp.getType().equals(type)
                    && temp.getCode().equals(code)) {
                return temp;
            }
        }
        return null;
    }
}
