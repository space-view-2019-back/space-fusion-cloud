package com.ht.cloud.model.vo.ding;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.ht.cloud.model.dto.ding.DingMsgConfigDTO;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.model.entity.RSatelliteDingRobot;
import com.ht.cloud.utils.ServiceUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DingBootVo {

    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 机器人webhook
     */
    private String webhook;

    /**
     * 机器人自签key
     */
    private String signKey;

    /**
     * 机器人名称
     */
    private String name;

    /**
     * 状态  f 关闭 t 开启
     */
    private boolean enable;

    /**
     * 系统内置机器人
     */
    @JsonIgnore
    private boolean sys;

    /**
     * 卫星消息配置集合
     */
    private List<DingMsgConfigVo> configList;


}
