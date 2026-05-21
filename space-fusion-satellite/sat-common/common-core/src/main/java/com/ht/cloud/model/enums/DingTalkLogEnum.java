package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.sf.core.model.vo.VueSelectVO;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum DingTalkLogEnum {

    PARAM_ERROR(1, "参数报错"),
    EXIT_ENTRY(2, "出入境提醒"),
    SERVICE_DISCONNECT(3, "与服务器断开连接"),
    PARAM_LOG(4, "参数日志"),
    APPROVAL_LOG(5, "审批日志"),
    AFTER_JUDGE_ERROR(6, "后判异常"),
    SEND_TO_STATION(7, "指令发往地面站异常"),
    TASK_REMIND(8, "排布任务提醒"),
    TELEMETRY_SUMMARY(9, "圈次汇总"),
    DATA_TRANS_SUMMARY(11, "数传圈次汇总"),
    STATION_EXCEPTION(12, "地面站标识异常"),
    DATA_TRANS_MATCH_ERROR(13, "数传圈次匹配异常"),
    DEPART_USER(14, "疑似离职人员"),
    INS_UPLOAD_APP(15, "8511指令上注申请"),
    INS_HIGH_SPEED_UPLOAD_APP(16, "8511高速上注申请"),
    PLAN_STATION_HY_APP(17, "寰宇计划资源申请通知"),
    AIS_RECEIVE_ERROR(18, "AIS数据接收异常"),
    HY_TASK_PUSH(19, "HY任务推送"),
    ORBIT_RAAN_EXCEPTION(20, "卫星漂移判定异常"),
    /**
     * tle报警
     */
    TLE_ALARM(21, "tle报警"),
    ;

    @JsonValue
    @EnumValue
    private final Integer value;
    private final String desc;

    @JsonCreator
    public static DingTalkLogEnum getEntityByCode(Integer code) {
        for (DingTalkLogEnum ety : DingTalkLogEnum.values()) {
            if (ety.getValue().equals(code)) {
                return ety;
            }
        }
        return null;
    }

    public VueSelectVO transVo() {
        return new VueSelectVO(desc, value);
    }
}
