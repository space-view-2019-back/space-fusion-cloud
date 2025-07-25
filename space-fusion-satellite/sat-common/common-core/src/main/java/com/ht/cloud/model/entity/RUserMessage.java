package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.bo.watch.DingHandleConfigDTO;
import com.ht.cloud.model.enums.MessageTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author LJH
 * @since 2021-04-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class RUserMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 提示类型
     * 1 - 正常信息
     * 2 - 警告信息
     * 3 - 错误信息
     */
    private Integer type;

    /**
     * 消息标题
     */
    private String title;

    /**
     * 消息体
     */
    private String message;

    private LocalDateTime insertTime = LocalDateTime.now();

    /**
     * 消息标签
     */
    private String label;

    private MessageTypeEnum msgType;

    private String paramInfo;

    @TableField(exist = false)
    private BSatellite satellite;

    @TableField(exist = false)
    private BParamData paramData;

    @TableField(exist = false)
    private DingHandleConfigDTO dingHandleConfig;

    /**
     * 数据参数
     */
    @TableField(exist = false)
    private String param;

    public RUserMessage() {
    }

    public RUserMessage(Integer type, String title, String message, String paramInfo, BSatellite satellite, String label) {
        this.type = type;
        this.title = title;
        this.message = message;
        this.paramInfo = paramInfo;
        this.satellite = satellite;
        this.label = label;
        this.msgType = MessageTypeEnum.PARAM_ERROR;
    }
}
