package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2022-02-22
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BUserSequence implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 序列名称
     */
    private String name;

    /**
     * 序列描述
     */
    private String description;

    /**
     * 插入时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime insertTime;

    /**
     * 序列顺序
     */
    private Integer sort;

    /**
     * 用户id，对应s_user表id
     */
    private Long userId;

    /**
     * 卫星id，对应b_satellite表id
     */
    private Long satelliteId;

    /*========================以下为自定义参数========================*/
    /**
     * 用户指令序列详情
     */
    @TableField(exist = false)
    private List<RUserSequenceInstruction> userSequenceInstructions;


    public BUserSequence(Long id, String name, String description, Long satelliteId, Long userId) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.satelliteId = satelliteId;
        this.userId = userId;
        this.insertTime = LocalDateTime.now();
    }
}
