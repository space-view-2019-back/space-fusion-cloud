package com.ht.cloud.model.dto.meeting;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 其他联调信息DTO
 */
@Data
@NoArgsConstructor
public class UnionDebugMeetingRecordDTO {

    //============= 密级基础信息 =============//
    /** 会议密级（示例值：绝密/机密/秘密） */
    private String secretLevel;

    /** 使用会议室数量 */
    private Integer roomCount;

    //============= 深圳会址信息 =============//
    /** 深圳会议室地点 */
    private String szLocation;

    /** 深圳会议室名称 */
    private String szRoomName;

    /** 深圳联系人姓名 */
    private String szContactName;

    /** 深圳联系电话 */
    private String szContactPhone;

    /** 深圳东方红联系人 */
    private String szDongfanghongContact;

    //============= 对方会址信息 =============//
    /** 对方会议室地点 */
    private String counterpartLocation;

    /** 对方会议室名称 */
    private String counterpartRoomName;

    /** 对方联系人 */
    private String counterpartContact;

    /** 对方联系电话 */
    private String counterpartPhone;

    //============= 会务详情 =============//
    /** 是否连接参会设备（true/false） */
    private Boolean deviceConnection;

    /** 参会人数 */
    private Integer participantNumber;

    /** 是否需要桌签（true/false） */
    private Boolean needDeskSign;

}
