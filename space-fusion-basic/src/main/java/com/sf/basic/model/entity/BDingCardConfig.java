package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;

import com.sf.core.model.enums.DingCardTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-08-06
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_ding_card_config")
public class BDingCardConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 卡片类型
     */
    private DingCardTypeEnum cardType;

    /**
     * 卡片名称
     */
    private String name;

    /**
     * 模板编号
     */
    private String templateNo;

    /**
     * true: 跳转控制台	false: 右侧抽屉
     */
    private Boolean openConsole;

    /**
     * 重定向地址
     */
    private String redirectUrlCfg;

    /**
     * 卡片内容配置模板(优先级别高)
     */
    private String cardContentCfg;
}
