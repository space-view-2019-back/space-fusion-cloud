package com.ht.cloud.model.dto.meeting;

import com.ht.cloud.annotation.ValidJson;
import com.ht.cloud.enums.MeetingRoomStatusEnum;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.sf.core.utils.RegexUtil;
import jakarta.validation.constraints.*;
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
     * id，更新就加上id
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
    @Pattern(regexp = RegexUtil.IP_FORMAT_REG ,message = "ip格式异常")
    private String internalIpAddress;

    /**
     * 会议室责任人
     */
    @NotBlank(message = "会议室责任人必选")
    @ValidJson(targetType = List.class, message = "会议室责任人，必须为JSON数组格式，并且至少选{minElements}人", minElements = 1)
    private String responsibleUserIds;

    /**
     * 会议室审批人
     */
    @NotBlank(message = "会议室审批人非必选，但是需要有结构")
    @ValidJson(targetType = List.class, message = "会议室审批人，必须为JSON数组格式")
    private String applyUserIds;

    /**
     * 会议室默认抄送
     */
    @NotBlank(message = "会议室默认抄送非必选，但是需要有结构")
    @ValidJson(targetType = List.class, message = "会议室默认抄送，必须为JSON数组格式")
    private String applyCopyUserIds;

    /**
     * 会议室状态
     */
    @NotNull(message = "必须选择会议室状态")
    private MeetingRoomStatusEnum status;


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
     * 会议室服务人员
     */
    @NotBlank(message = "会议室服务人员必选")
    @ValidJson(targetType = List.class, message = "会议室服务人员，必须为JSON数组格式，并且至少选{minElements}人", minElements = 1)
    private String serviceStaffUserIds;


    /**
     * 会议室设备id列表
     */
    private List<String> meetingRoomDeviceIds;

    public BMeetingRoom transEty() {
        BMeetingRoom bMeetingRoom = new BMeetingRoom(name, pic, chairNum, internalIpAddress, responsibleUserIds, applyUserIds, applyCopyUserIds, status, needApply, location, remark, serviceStaffUserIds);
        bMeetingRoom.setId(id);
        return bMeetingRoom;
    }

}
