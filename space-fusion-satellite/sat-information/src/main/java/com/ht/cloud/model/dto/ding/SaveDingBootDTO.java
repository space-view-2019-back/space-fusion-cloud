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
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;
import java.util.List;

@Schema(description = "保存钉钉机器人配置DTO")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SaveDingBootDTO {

    /**
     * 主键-int8雪花算法
     */
    @Schema(description = "主键ID，新增时为空")
    private Long id;

    /**
     * 机器人webhook
     */
    @Schema(description = "机器人webhook地址", required = true)
    @NotBlank
    private String webhook;

    /**
     * 机器人自签key
     */
    @Schema(description = "机器人签名密钥", required = true)
    @NotBlank
    private String signKey;

    /**
     * 机器人名称
     */
    @Schema(description = "机器人名称，长度2-30字符", required = true, example = "测试机器人")
    @NotBlank
    @Size(min = 2, max = 30)
    private String name;

    /**
     * 卫星消息配置集合
     */
    @Schema(description = "卫星消息配置列表")
    private List<DingMsgConfigDTO> configList;


    public BDingTalkRobot transEty() {
        Long gid = ObjectUtil.isNull(id) ? IdUtil.getSnowflakeNextId() : id;
        return new BDingTalkRobot(gid, webhook, signKey, name, ServiceUtil.instance.isTest());
    }

    public List<RSatelliteDingRobot> transList(Long dingId) {
        return configList.stream().map(item -> item.transEty(dingId)).toList();
    }
}
