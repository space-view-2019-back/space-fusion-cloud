package com.ht.cloud.model.vo.ding;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.ht.cloud.model.dto.ding.DingMsgConfigDTO;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.model.entity.RSatelliteDingRobot;
import com.ht.cloud.utils.ServiceUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "钉钉机器人视图对象")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DingBootVo {

    /**
     * 主键-int8雪花算法
     */
    @Schema(description = "主键ID")
    private Long id;

    /**
     * 机器人webhook
     */
    @Schema(description = "机器人webhook地址")
    private String webhook;

    /**
     * 机器人自签key
     */
    @Schema(description = "机器人签名密钥")
    private String signKey;

    /**
     * 机器人名称
     */
    @Schema(description = "机器人名称")
    private String name;

    /**
     * 状态  f 关闭 t 开启
     */
    @Schema(description = "是否启用")
    private boolean enable;

    /**
     * 系统内置机器人
     */
    @Schema(description = "是否为系统内置机器人", hidden = true)
    @JsonIgnore
    private boolean sys;

    /**
     * 卫星消息配置集合
     */
    @Schema(description = "卫星消息配置列表")
    private List<DingMsgConfigVo> configList;


}
