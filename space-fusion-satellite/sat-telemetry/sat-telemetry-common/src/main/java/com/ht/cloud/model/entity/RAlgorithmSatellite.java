package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 算法关联卫星
 * </p>
 *
 * @author Wh
 * @since 2026-03-01
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_algorithm_satellite")
public class RAlgorithmSatellite implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 算法id
     */
    private Long algorithmId;

    /**
     * 关联的卫星id
     */
    private Long satelliteId;

    /**
     * 创建人
     */
    private Long createBy;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 更新人
     */
    private Long updateBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 参数映射
     */
    private String paramMapping;
}
