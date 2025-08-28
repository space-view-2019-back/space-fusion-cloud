package com.ht.cloud.model.bo;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
public class RUserSubscribeBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * user表id
     */
    private Long userId;

    /**
     * messaeg表id
     */
    private Long messageId;

    /**
     * 信息入库时间
     */
    private LocalDateTime insertTime;

    /**
     * 用户阅读信息时间
     */
    private LocalDateTime readTime;
    /**
     * 消息内容
     */
    private String message;
    /**
     * 消息标题
     */
    private String title;
    /**
     * 卫星名
     */
    private String satelliteName;

}
