package com.ht.cloud.model.vo.ding;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DingMsgConfigVo {

    /**
     * id
     */
    private Long id;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 消息类型配置
     */
    @JsonInclude
    private String msgCfg;


    /**
     * 消息类型集合
     */
    private List<DingTalkLogEnum> msgTypes;

    public void initMsg() {
        this.msgTypes = JacksonUtil.jsonToList(msgCfg, DingTalkLogEnum.class);
    }

}
