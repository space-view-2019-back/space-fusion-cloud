package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.annotation.ValidJson;
import com.ht.cloud.enums.MeetingRoomLimitTimeTypeEnum;
import com.ht.cloud.enums.MeetingRoomStatusEnum;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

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
    @Pattern(regexp = RegexUtil.IP_FORMAT_REG ,message = "ip格式异常")
    private String internalIpAddress;


    /**
     * 会议室责任人
     */
    @NotEmpty(message = "至少选择一个责任人")
    @Size(min = 1, message = "至少选择一个责任人")
    private List<Long> responsibleUserIdList;


    /**
     * 会议室审批人
     */
    private List<Long> applyUserIdList;


    /**
     * 会议室默认抄送
     */
    private List<Long> applyCopyUserIdList;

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
    @Size(min = 1, message = "至少选择一个会议服务人员")
    @NotEmpty(message = "至少选择一个会议服务人员")
    private List<Long> serviceStaffUserIdList;

    /**
     * 会议室设备id列表
     */
    private List<String> meetingRoomDeviceIds;

    /**
     * 限制时间窗口类型
     */
    private MeetingRoomLimitTimeTypeEnum limitTimeType = MeetingRoomLimitTimeTypeEnum.NO_LIMIT;

    public BMeetingRoom transEty() {

        String responsibleUserIds = null;
        if(CollectionUtil.isNotEmpty(responsibleUserIdList)){
            // 转换成String List
            responsibleUserIds = JacksonUtil.toJsonString(responsibleUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            responsibleUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        String applyUserIds = null;
        if(CollectionUtil.isNotEmpty(applyUserIdList)){
            // 转换成String List
            applyUserIds = JacksonUtil.toJsonString(applyUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            applyUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        String applyCopyUserIds = null;
        if(CollectionUtil.isNotEmpty(applyCopyUserIdList)){
            // 转换成String List
            applyCopyUserIds = JacksonUtil.toJsonString(applyCopyUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            applyCopyUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        String serviceStaffUserIds = null;
        if(CollectionUtil.isNotEmpty(serviceStaffUserIdList)){
            // 转换成String List
            serviceStaffUserIds = JacksonUtil.toJsonString(serviceStaffUserIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            serviceStaffUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        // 不需要审批，即使前端传了审批人，都抹除
        if(!needApply){
            applyUserIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        BMeetingRoom bMeetingRoom = new BMeetingRoom(name, pic, chairNum, internalIpAddress, responsibleUserIds, applyUserIds, applyCopyUserIds, needApply, location, remark, serviceStaffUserIds, limitTimeType);
        bMeetingRoom.setId(id);
        return bMeetingRoom;
    }

}
