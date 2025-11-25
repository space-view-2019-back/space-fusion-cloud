package com.sf.quality.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 型号角色字典VO
 *
 * @author system
 * @since 2025-11-24
 */
@Data
@Accessors(chain = true)
public class WaveModelRoleDictVO {

    /**
     * 显示名称（型号名称或角色名称）
     */
    private String label;

    /**
     * 值（型号ID或角色ID）
     */
    private Long value;

    /**
     * 子节点列表
     */
    private List<WaveModelRoleDictVO> children;
}

