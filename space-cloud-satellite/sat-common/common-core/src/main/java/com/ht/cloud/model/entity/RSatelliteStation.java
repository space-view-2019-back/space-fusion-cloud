package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author LJH
 * @since 2021-03-31
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class RSatelliteStation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 对应satellite表主键
     */
    private Long satelliteId;

    /**
     * 卫星对应的地面站id
     */
    private Long stationId;
    /**
     * 卫星地面站关联是否可用
     */
    private Boolean status;


}
