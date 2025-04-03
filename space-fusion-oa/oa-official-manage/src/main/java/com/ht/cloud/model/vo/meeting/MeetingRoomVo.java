package com.ht.cloud.model.vo.meeting;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.enums.MeetingRoomStatusEnum;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.enums.TemplateTypeEnum;
import com.ht.cloud.model.vo.ProcessNodeDetailVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingRoomVo {

    /**
     * ID
     */
    private Long id;

    /**
     * 会议名称
     */
    private String name;

    /**
     * 会议室头像
     */
    private String pic;

    /**
     * 坐席人数
     */
    private Integer chairNum;


    /**
     * 内网ip地址
     */
    private String internalIpAddress;

    /**
     * 会议室责任人id json数组
     */
    private String responsibleUserIds;


    /**
     * 会议室审批人id json数组
     */
    private String applyUserIds;


    /**
     * 会议室默认抄送人id json数组
     */
    private String applyCopyUserIds;


    /**
     * 会议室状态
     */
    private MeetingRoomStatusEnum status;

    /**
     * 会议室是否需要审批
     */
    private Boolean needApply;

    /**
     * 所在位置
     */
    private String location;

    /**
     * 备注
     */
    private String remark;

    /**
     * 设备id json数组
     */
    private String meetingRoomDeviceIds;

    /**
     * 会议服务人员
     */
    private String serviceStaffUserIds;

    /**
     * 是否锁会
     */
    private Boolean lockSign;

    /**
     * 会议列表
     */
    List<MeetingVo> meetingVoList;

}
