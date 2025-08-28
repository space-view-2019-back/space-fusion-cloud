package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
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
 * @author JiachengLai
 * @since 2021-06-02
 */
@Data
@NoArgsConstructor
public class BConstellation {

    /**
     * 主键-雪花算法
     */
    private Long id;

    /**
     * 星座名
     */
    private String constellationName;

    /**
     * 星座描述
     */
    private String constellationDesc;

    /**
     * AIT标识
     */
    private boolean aitFlag;

    /**
     * 卫星列表
     */
    @TableField(exist = false)
    private List<BSatellite> satelliteList;

    public BConstellation(Long id, String constellationName) {
        this.id = id;
        this.constellationName = constellationName;
        this.constellationDesc = constellationName;
        this.aitFlag = true;
    }
}
