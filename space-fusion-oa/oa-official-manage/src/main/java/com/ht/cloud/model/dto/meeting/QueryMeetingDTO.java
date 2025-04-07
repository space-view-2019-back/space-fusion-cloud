package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingStatusShowEnum;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryMeetingDTO extends Page<MeetingRoomVo> {

    /**
     * 会议主题
     */
    private String subject;

    /**
     * 会议开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 会议结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

    /**
     * 是否与我相关
     */
    private Boolean whetherAboutMe = false;

    /**
     * 与我相关的我的id，不传
     */
    private Long currentUserId;

    /**
     * 部门id
     */
    private Long chargeDeptId;

    /**
     * 展示会议状态
     */
    private MeetingStatusShowEnum statusShowEnum;

    /**
     * 参会人id List
     */
    private List<Long> meetingJoinUserIdsList;


    /**
     * 是否需要查询参会人表，不传
     */
    private Boolean needJoinUserTable = false;

    public CommonResponse<?> checkParams() {
        //如果选择了开始或者结束时间，任意一个，则另外一个不能不选
        if (Objects.nonNull(startTime) ^ Objects.nonNull(endTime)) {
            return CommonResponse.validateError("开始时间和结束时间必须同时选择");
        }
        // 如果两个时间不为空则开始时间不能在结束时间之后
        if (Objects.nonNull(startTime) && Objects.nonNull(endTime) && startTime.isAfter(endTime)) {
            return CommonResponse.validateError("开始时间不能在结束时间之后");
        }
        return CommonResponse.success();
    }

    public void makeParam(){
        // 防止前端传值，后端设置为初始值
        currentUserId = null;
        needJoinUserTable = false;
        if(Objects.nonNull(whetherAboutMe)){
            // 如果查询的是当前用户相关的会议，则设置当前用户ID
            if(whetherAboutMe){
                currentUserId = SpaceFusionStpUtil.getLoginId();
                // 需要查询参会人表
                needJoinUserTable = true;
            }
        }
        if(CollectionUtil.isNotEmpty(meetingJoinUserIdsList)){
            // 需要查询参会人表
            needJoinUserTable = true;
        }
    }
}
