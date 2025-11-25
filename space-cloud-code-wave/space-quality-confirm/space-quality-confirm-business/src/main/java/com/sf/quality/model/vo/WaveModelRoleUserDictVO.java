package com.sf.quality.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 型号角色用户字典VO
 *
 * @author system
 * @since 2025-11-24
 */
@Data
@Accessors(chain = true)
public class WaveModelRoleUserDictVO {

    /**
     * 显示名称（型号名称、角色名称或用户昵称）
     */
    private String label;

    /**
     * 值（型号ID、角色ID或用户ID）
     */
    private Long value;

    /**
     * 子节点列表
     */
    private List<WaveModelRoleUserDictVO> children;
}

