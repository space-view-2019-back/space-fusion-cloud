package com.ht.cloud.model.dto.ding;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class QueryDingBootDTO {

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 消息类型
     */
    private DingTalkLogEnum msgType;

    /**
     * 匹配信息
     */
    private String queryInfo;

    /**
     * 是否启用
     */
    private Boolean enable;

    /**
     * 是否为测试
     */
    private boolean test;

    /**
     * 显示内置钉钉
     */
    private Boolean sys;

}
