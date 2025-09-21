package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-08-30
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RUserSubscribeGroup implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 订阅组名称
     */
    private String groupName;

    /**
     * 用户id
     */
    private Long userId;
    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 订阅组创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    /**
     * 订阅组内包含的参数id集合
     */
    @TableField(exist = false)
    private List<Long> paramIds;

    /**
     * 订阅组内包含的参数集合
     */
    @Builder.Default
    @TableField(exist = false)
    private List<BParam> params = new ArrayList<>();

    /**
     * 是否被订阅
     */
    @TableField(exist = false)
    private boolean subscribe;

}
