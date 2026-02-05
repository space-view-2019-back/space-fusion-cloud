package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2020-10-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class SDingTalkLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 错误类型（1-参数报错 2-出入境提醒 3-与服务器断开连接）
     */
    private DingTalkLogEnum type;

    /**
     * 消息标题
     */
    private String title;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 钉钉机器人webhook
     */
    private String webhook;

    /**
     * b_satellite表id
     */
    private Long satelliteId;

    /**
     * 机器人ID
     */
    private Long robotId;

    /**
     * 是否成功发送消息到钉钉群
     */
    private Boolean isSendSuccess;

    /**
     * 日志插入时间
     */
    private LocalDateTime insertTime;

//    /**
//     * 关联ID(按类型不同，关联的表不同)
//     */
//    private Long refId;

    /**
     * 关联信息
     */
    private  String refInfo;

    /*========================以下为自定义参数========================*/

    @TableField(exist = false)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime[] timeRange;
}
