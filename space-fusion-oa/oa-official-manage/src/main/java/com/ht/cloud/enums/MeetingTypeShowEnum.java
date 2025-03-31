package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 前端展示会议类型，返回type
 */
@Getter
@AllArgsConstructor
public enum MeetingTypeShowEnum {


    /**
     * 涉密会议
     */
    M("M", "涉密会议"),

    /**
     * 视频会议
     */
    VIDEO("视频", "视频会议");


    @EnumValue
    @JsonValue
    private final String type;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static MeetingTypeShowEnum getEnum(String type) {
        MeetingTypeShowEnum[] enums = MeetingTypeShowEnum.values();
        for (MeetingTypeShowEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    //如果whetherVideo是true返回VIDEO，否则如果whetherInSecret是true返回M
    public static String getType(Boolean whetherVideo, Boolean whetherInSecret) {
        // 如果两个都是null，则返回null
        if (whetherVideo == null && whetherInSecret == null) {
            return null;
        }
        if (whetherVideo) {
            return VIDEO.getType();
        } else if (whetherInSecret) {
            return M.getType();
        } else {
            return null;
        }
    }


}
