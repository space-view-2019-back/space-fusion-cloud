package com.ht.cloud.model.enums;

import com.ht.cloud.constant.SatGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ServiceLogTypeEnum {

    /* sat-information */
    INFORMATION_TCP_TELEMETRY_RECEIVE(SatGlobalConstant.SAT_INFORMATION, 101, false, "TCP遥测接收"),
    INFORMATION_TCP_INSTRUCTION_ACK(SatGlobalConstant.SAT_INFORMATION, 102, false, "TCP指令应答"),
    INFORMATION_TCP_INSTRUCTION_SEND(SatGlobalConstant.SAT_INFORMATION, 103, true, "TCP指令发送"),
    INFORMATION_TCP_LINK_RETENTION(SatGlobalConstant.SAT_INFORMATION, 104, false, "TCP链路保持"),
    INFORMATION_FTP_DATA_PUSH(SatGlobalConstant.SAT_INFORMATION, 105, true, "FTP数据推送"),
    INFORMATION_DING_TALK_PUSH(SatGlobalConstant.SAT_INFORMATION, 106, false, "钉钉信息推送"),
    INFORMATION_API_PUSH(SatGlobalConstant.SAT_INFORMATION, 107, true, "外部消息通知"),
    INFORMATION_API_TLE_GAIN(SatGlobalConstant.SAT_INFORMATION, 108, false, "外部信息TLE获取"),

    /* sat-telemetry */
    TELEMETRY_UNPACK(SatGlobalConstant.SAT_TELEMETRY, 201, false, "遥测解析"),
    PARAM_CHECK_ERROR(SatGlobalConstant.SAT_TELEMETRY, 801, true, "参数判读"),

    /* sat-data-transmission */
    DATA_TRANSMISSION_PARSE(SatGlobalConstant.SAT_DATA_TRANSMISSION, 301, true, "数传解析"),
    DATA_TRANSMISSION_AIS_OHX_PUSH(SatGlobalConstant.SAT_DATA_TRANSMISSION, 302, false, "瓯海星AIS推送"),

    /* sat-task */
    TASK_MANAGE(SatGlobalConstant.SAT_TASK, 401, true, "任务管理"),
    TASK_CARETAKER(SatGlobalConstant.SAT_TASK, 402, true, "值班计划"),
    TASK_CARETAKER_APPROVAL(SatGlobalConstant.SAT_TASK, 403, true, "值班计划审批"),

    /* sat-station */
    STATION_MANAGE(SatGlobalConstant.SAT_STATION, 501, false, "地面站资源"),

    /* sat-satellite */
    SATELLITE_MANAGE(SatGlobalConstant.SAT_SATELLITE, 601, true, "卫星资源"),
    SATELLITE_SATTION_CONNECT(SatGlobalConstant.SAT_SATELLITE, 602, true, "卫星地面站关联"),
    SATELLITE_SATTION_DISCONNECT(SatGlobalConstant.SAT_SATELLITE, 603, true, "卫星地面站解除关联"),
    SATELLITE_ROBOT_MANAGE(SatGlobalConstant.SAT_SATELLITE, 604, false, "机器人管理"),
    SATELLITE_ROBOT_REMOVE(SatGlobalConstant.SAT_SATELLITE, 605, false, "机器人移除"),

    /* sat-user */
    USER_MANAGE(SatGlobalConstant.SAT_USER, 701, true, "用户管理"),
    USER_ROLE_MANAGE(SatGlobalConstant.SAT_USER, 702, true, "角色管理"),
    USER_PERMISSION_MANAGE(SatGlobalConstant.SAT_USER, 703, true, "权限管理"),
    USER_SUBSCRIBE_MANAGE(SatGlobalConstant.SAT_USER, 704, true, "订阅管理"),
    USER_LOGIN(SatGlobalConstant.SAT_USER, 705, false, "用户登录"),
    USER_LOGOUT(SatGlobalConstant.SAT_USER, 706, false, "用户退出"),
    USRE_SUBSCRIPTION(SatGlobalConstant.SAT_USER, 707, false, "用户新增参数订阅"),
    USER_UNSUBSCRIBE(SatGlobalConstant.SAT_USER, 708, false, "用户取消参数订阅"),

    /*sat-instruction*/
    INSTRUCTION_JUDGE(SatGlobalConstant.SAT_INSTRUCTRION, 901, true, "指令前后判"),
    INSTRUCTION_HY_API(SatGlobalConstant.SAT_INSTRUCTRION, 902, false, "寰宇遥控记录"),
    INSTRUCTION_DATA_TRANS(SatGlobalConstant.SAT_INSTRUCTRION, 903, false, "智能重传指令记录"),

    /*sat_migrate*/
    SAT_MIGRATE_ERROR_FRAME(SatGlobalConstant.SAT_MIGRATE, 1101, false, "错误遥测帧"),
    SAT_MIGRATE_ERROR_PARAM(SatGlobalConstant.SAT_MIGRATE, 1102, false, "错误遥测参"),
    SAT_MIGRATE_ERROR_PACKAGE(SatGlobalConstant.SAT_MIGRATE, 1103, false, "错误遥测包"),

    /*sat_basic*/
    BASIC_TELEMETRY_PLAN_REMOVE(SatGlobalConstant.SAT_BASIC, 1201, true, "圈次计划删除"),
    BASIC_INS_REMOVE(SatGlobalConstant.SAT_BASIC, 1202, true, "指令删除"),
    WATCH_RULE_REMOVE(SatGlobalConstant.SAT_BASIC, 1203, true, "判读规则删除");

    /**
     * 对应的微服务名
     */
    private String service;

    /**
     * 日志类型
     */
    private Integer type;

    /**
     * 标志该类型是否必须含有ID
     */
    private boolean needId;
    /**
     * 日志类型描述
     */
    private String description;


    public static ServiceLogTypeEnum getEtyByType(Integer type) {
        ServiceLogTypeEnum[] enums = ServiceLogTypeEnum.values();
        for (ServiceLogTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
       throw new InvalidParamException("type 错误");
    }

}
