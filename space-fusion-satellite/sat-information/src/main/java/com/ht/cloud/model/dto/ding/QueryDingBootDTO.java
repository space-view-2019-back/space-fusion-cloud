package com.ht.cloud.model.dto.ding;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "钉钉机器人查询DTO")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class QueryDingBootDTO {

    /**
     * 卫星ID
     */
    @Schema(description = "卫星ID")
    private Long satelliteId;

    /**
     * 消息类型
     */
    @Schema(description = "消息类型")
    private DingTalkLogEnum msgType;

    /**
     * 匹配信息
     */
    @Schema(description = "匹配信息")
    private String queryInfo;

    /**
     * 是否启用
     */
    @Schema(description = "是否启用")
    private Boolean enable;

    /**
     * 是否为测试
     */
    @Schema(description = "是否为测试模式")
    private boolean test;

    /**
     * 显示内置钉钉
     */
    @Schema(description = "是否显示内置钉钉机器人")
    private Boolean sys;

}
