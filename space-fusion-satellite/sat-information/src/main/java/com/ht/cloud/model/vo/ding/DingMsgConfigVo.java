package com.ht.cloud.model.vo.ding;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.sf.core.utils.JacksonUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "钉钉消息配置视图对象")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DingMsgConfigVo {

    /**
     * id
     */
    @Schema(description = "配置ID")
    private Long id;

    /**
     * 卫星ID
     */
    @Schema(description = "卫星ID")
    private Long satelliteId;

    /**
     * 消息类型配置
     */
    @Schema(description = "消息类型配置JSON字符串")
    @JsonInclude
    private String msgCfg;


    /**
     * 消息类型集合
     */
    @Schema(description = "消息类型列表")
    private List<DingTalkLogEnum> msgTypes;

    public void initMsg() {
        this.msgTypes = JacksonUtil.jsonToList(msgCfg, DingTalkLogEnum.class);
    }

}
