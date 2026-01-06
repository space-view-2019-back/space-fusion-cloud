package com.ht.cloud.model.dto.ding;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.model.entity.RSatelliteDingRobot;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.utils.ServiceUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "钉钉消息配置DTO")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DingMsgConfigDTO {

    /**
     * 卫星ID
     */
    @Schema(description = "卫星ID", required = true)
    @NotNull
    private Long satelliteId;


    /**
     * 消息类型集合
     */
    @Schema(description = "消息类型列表", required = true)
    @NotNull
    private List<DingTalkLogEnum> msgTypes;


    public RSatelliteDingRobot transEty(Long dingId) {
        return new RSatelliteDingRobot(satelliteId, dingId, msgTypes);
    }

}
