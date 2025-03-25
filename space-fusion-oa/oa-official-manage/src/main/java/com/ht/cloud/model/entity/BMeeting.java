package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 会议表
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_meeting")
public class BMeeting implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 会议主题
     */
    private String subject;

    /**
     * 会议议题
     */
    private String topic;

    /**
     * 会议室id
     */
    private Long meetingRoomId;

    /**
     * 主持人名称
     */
    private String hostUserName;

    /**
     * 参会人关联id，中间表id
     */
    private Long mettingJoinUserTableId;

    /**
     * 抄送人
     */
    private String applyCopyUserIds;

    /**
     * 是否私密 0非私密 1私密
     */
    private Integer whetherPrivate;

    /**
     * 提醒方式
     */
    private Integer warnWay;

    /**
     * 提醒方式 1钉钉通知
     */
    private Integer notifyWay;

    /**
     * 是否视频会议 0否 1是
     */
    private Integer whetherVideo;

    /**
     * 是否视频会议 0否 1是
     */
    private Integer whetherNoPaper;

    /**
     * 是否秘密会议 0否 1是
     */
    private Integer whetherInSecret;

    /**
     * 会议开始时间
     */
    private LocalDateTime startTime;

    /**
     * 会议结束时间
     */
    private LocalDateTime endTime;

    /**
     * 备注
     */
    private String remark;

    /**
     * 添加人
     */
    private Long createUserId;

    /**
     * 添加时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private Long updateUserId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 会议状态
     */
    private Integer status;

    /**
     * 主持人user_id
     */
    private Long hostUserId;
}
