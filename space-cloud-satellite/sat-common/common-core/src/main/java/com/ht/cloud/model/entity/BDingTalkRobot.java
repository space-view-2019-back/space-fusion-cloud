package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author Wh
 * @since 2021-03-18
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BDingTalkRobot implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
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
    private boolean sys;

    /**
     * 是否测试  f 正式 t 测试
     */
    private boolean test;


    public BDingTalkRobot(Long id, String webhook, String signKey, String name, boolean test) {
        this.id = id;
        this.webhook = webhook;
        this.signKey = signKey;
        this.name = name;
        this.enable = true;
        this.test = test;
    }
}
