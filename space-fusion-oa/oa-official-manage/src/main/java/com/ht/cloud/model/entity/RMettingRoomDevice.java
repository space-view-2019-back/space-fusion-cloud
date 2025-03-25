package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 会议室设备关联表
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_metting_room_device")
public class RMettingRoomDevice implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 会议室id
     */
    private Long mettingRoomId;

    /**
     * 设备id
     */
    private Long deviceId;
}
