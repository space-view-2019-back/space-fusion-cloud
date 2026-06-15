package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.MeetingRoomLimitTimeTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 会议室信息表
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@TableName("b_meeting_room")
public class BMeetingRoom implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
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
     * 会议室责任人
     */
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
    private Boolean needApply;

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
     * 所在位置
     */
    private String location;

    /**
     * 备注
     */
    private String remark;

    /**
     * 会议室服务人员
     */
    private String serviceStaffUserIds;

    /**
     * 是否锁定
     */
    private Boolean lockSign;

    /**
     * 是否删除
     */
    private Boolean deleteFlag;

    /**
     * 限制时间窗口类型
     */
    private MeetingRoomLimitTimeTypeEnum limitTimeType;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 是否区域锁定
     */
    private Boolean periodLockSign;


    public BMeetingRoom(String name, String pic, Integer chairNum, String internalIpAddress, String responsibleUserIds, String applyUserIds, String applyCopyUserIds, Boolean needApply, String location, String remark, String serviceStaffUserIds, MeetingRoomLimitTimeTypeEnum limitTimeType) {
        this.name = name;
        this.pic = pic;
        this.chairNum = chairNum;
        this.internalIpAddress = internalIpAddress;
        this.responsibleUserIds = responsibleUserIds;
        this.applyUserIds = applyUserIds;
        this.applyCopyUserIds = applyCopyUserIds;
        this.needApply = needApply;
        this.location = location;
        this.remark = remark;
        this.serviceStaffUserIds = serviceStaffUserIds;
        this.limitTimeType = limitTimeType;
    }
}
