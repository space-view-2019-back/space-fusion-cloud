package com.ht.cloud.model.dto.ding;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BBlockCategory;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.model.entity.RSatelliteDingRobot;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.utils.ServiceUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SaveDingBootDTO {

    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 机器人webhook
     */
    @NotBlank
    private String webhook;

    /**
     * 机器人自签key
     */
    @NotBlank
    private String signKey;

    /**
     * 机器人名称
     */
    @NotBlank
    @Size(min = 2, max = 30)
    private String name;

    /**
     * 卫星消息配置集合
     */
    private List<DingMsgConfigDTO> configList;


    public BDingTalkRobot transEty() {
        Long gid = ObjectUtil.isNull(id) ? IdUtil.getSnowflakeNextId() : id;
        return new BDingTalkRobot(gid, webhook, signKey, name, ServiceUtil.instance.isTest());
    }

    public List<RSatelliteDingRobot> transList(Long dingId) {
        return configList.stream().map(item -> item.transEty(dingId)).toList();
    }
}
