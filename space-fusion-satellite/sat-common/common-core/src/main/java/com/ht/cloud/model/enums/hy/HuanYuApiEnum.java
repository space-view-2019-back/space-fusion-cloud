package com.ht.cloud.model.enums.hy;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum HuanYuApiEnum {
    WORK_PLAN("work_plan", "设备工作计划接口"),
    FILE_PUSH_NOTIFY("file_push_notify", "文件推送到达通知接口"),
    INSTRUCTION_RECORD("instruction_record", "遥控操作记录通知接口"),
    EMERGENCY_APPLY("emergency_apply", "设备应急申请接口"),
    STATION_INFO("station_info", "地面站实时信息"),
    PARAM_PUSH("param_push", "参数推送"),
    INS_APPLICATION("ins_application", "上注指令申请结果推送"),
    INS_UPLOAD_RET("ins_upload_ret", "上注指令结果推送"),
    INS_SPEED_UPLOAD_UPLOAD_RET("ins_speed_upload_ret", "高速遥控上注结果推送"),
    PLAN_STATION_HY_APP("plan_station_hy_app", "寰宇地面站计划资源申请"),
    STATION_LIST_HY_SYNC("station_list_hy_sync", "寰宇地面站列表同步"),
    SATELLITE_FORMATION_PUSH("satellite_formation_push", "卫星编队构型控结果推送"),
    ZTE_TLE_PUSH("zte_tle_push", "中移TLE推送"),
    ZTE_GNSS_PUSH("zte_gnss_push", "中移GNSS推送"),
    ;

    private String funCode;
    private String funDesc;

    public static HuanYuApiEnum getEnumByType(String code) {
        HuanYuApiEnum[] enums = HuanYuApiEnum.values();
        for (HuanYuApiEnum temp : enums) {
            if (temp.getFunCode().equals(code)) {
                return temp;
            }
        }
        return null;
    }

}
