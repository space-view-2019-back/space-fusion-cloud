package com.ht.cloud.model.entity;


import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * @author WangHuan
 * @date 2021年4月16日
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RSatelliteDingRobot implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 对应satellite表主键
     */
    private Long satelliteId;

    /**
     * 钉钉机器人ID
     */
    private Long dingRobotId;

    /**
     * 消息类型列表
     */
    private String msgTypes;

    public RSatelliteDingRobot(Long satelliteId, Long dingRobotId, List<DingTalkLogEnum> msgTypes) {
        this.id = IdUtil.getSnowflakeNextId();
        this.satelliteId = satelliteId;
        this.dingRobotId = dingRobotId;
        this.msgTypes = JacksonUtil.toJsonString(msgTypes);
    }

}
