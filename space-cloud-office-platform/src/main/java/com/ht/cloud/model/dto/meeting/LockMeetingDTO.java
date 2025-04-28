package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingNotifyWayEnum;
import com.ht.cloud.enums.MeetingRoomLockTypeEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.enums.MeetingUnionDebugTypeEnum;
import com.ht.cloud.enums.MeetingVideoDoubleStreamTypeEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.model.entity.BMeeting;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 锁会DTO
 */
@Data
@NoArgsConstructor
public class LockMeetingDTO {

    /**
     * 锁定类型
     */
    @NotNull(message = "锁定类型不能为空")
    private MeetingRoomLockTypeEnum lockType;

    /**
     * 会议室id 非序列化json
     */
    private List<Long> meetingRoomIdList;

    /**
     * 是否锁定
     * true 锁定
     * false 解锁
     */
    @NotNull(message = "是否锁定不能为空")
    private Boolean lockSign;


    /**
     * 发送标题
     */
    @Size(max = 100, message = "发送标题长度不能超过100字")
    private String title;

    /**
     * 发送内容
     */
    @Size(max = 300, message = "发送内容长度不能超过300字")
    private String content;

    public CommonResponse<?> validate() {
        if (MeetingRoomLockTypeEnum.LOCK_APPOINT_ROOM.equals(this.lockType)) {
            if(CollectionUtil.isEmpty(this.meetingRoomIdList)){
                return CommonResponse.validateFailed("锁会指定会议室，必须传会议室id！");
            }
        }
        return CommonResponse.success();
    }

}
