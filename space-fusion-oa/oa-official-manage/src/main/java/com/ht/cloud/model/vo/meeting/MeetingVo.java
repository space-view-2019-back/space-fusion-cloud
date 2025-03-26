package com.ht.cloud.model.vo.meeting;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.enums.MeetingStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 会议表
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    private Long id;

    /**
     * 会议开始时间
     */
    private LocalDateTime startTime;

    /**
     * 会议结束时间
     */
    private LocalDateTime endTime;


    /**
     * 会议发起人
     */
    @JsonIgnore
    private Long promoterUserId;

    /**
     * 会议室id
     */
    private Long meetingRoomId;

    /**
     * 会议发起人名称
     */
    private String promoterUserName;

}
