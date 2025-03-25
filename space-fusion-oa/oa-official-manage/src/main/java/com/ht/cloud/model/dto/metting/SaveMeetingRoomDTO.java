package com.ht.cloud.model.dto.metting;

import com.ht.cloud.enums.MeetingRoomStatusEnum;
import com.ht.cloud.model.entity.BMeetingRoom;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 添加会议室DTO
 */
@Data
@NoArgsConstructor
public class SaveMeetingRoomDTO {


    /**
     * 更新就加上id
     */
    Long id;

    /**
     * 会议名称
     */
    @NotBlank(message = "会议室名称必填")
    private String name;

    /**
     * 会议室头像
     */
    @NotBlank(message = "会议室头像必选")
    private String pic;

    /**
     * 坐席人数
     */
    @NotNull(message = "坐席人数必填")
    @Min(value = 0,message = "坐席人数不能小于0")
    private Integer chairNum;


    /**
     * 内网ip地址
     */
    @NotBlank(message = "内网ip必填")
    private String internalIpAddress;

    /**
     * 会议室责任人
     */
    @NotBlank(message = "会议室责任人必选")
    private String responsibleUserIds;

    /**
     * 会议室审批人
     */
    private String applyUserIds;

    /**
     * 会议室默认抄送
     */
    private String applyCopyUserIds;


    /**
     * 会议室是否需要审批
     */
    @NotNull(message = "必须选择是否需要审批")
    private Boolean needApply;

    /**
     * 所在位置
     */
    @NotBlank
    @Size(max = 100, message = "所在位置长度不能超过100字符")
    private String location;

    /**
     * 备注
     */
    @Size(max = 500, message = "备注长度不能超过500字符")
    private String remark;

    /**
     * 设备名称列表json数组
     */
    private String mettingRoomDeviceNames;

    /**
     * 会议室设备id列表
     */
    private List<Long>  mettingRoomDeviceIds;

    public BMeetingRoom transEty(MeetingRoomStatusEnum status, Long loginId) {
        BMeetingRoom bMeetingRoom = new BMeetingRoom(name, pic, chairNum, internalIpAddress, responsibleUserIds, applyUserIds, applyCopyUserIds, status, needApply, location, remark, mettingRoomDeviceNames);
        bMeetingRoom.setId(id);
        bMeetingRoom.setCreateUserId(loginId);
        bMeetingRoom.setCreateTime(LocalDateTime.now());
        return bMeetingRoom;
    }

}
