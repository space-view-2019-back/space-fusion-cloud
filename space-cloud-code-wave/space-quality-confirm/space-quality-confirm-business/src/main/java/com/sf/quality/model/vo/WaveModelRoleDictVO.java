package com.sf.quality.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 型号绑定角色字典VO
 *
 * @author Wh
 * @since 2025-11-25
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class WaveModelRoleDictVO {

    /**
     * 字典标签（型号名称-角色名称）
     */
    private String label;

    /**
     * 字典值（记录ID）
     */
    private Long value;

    /**
     * 子节点列表（用户列表）
     */
    private List<WaveModelRoleUserDictVO> children;

    public WaveModelRoleDictVO(String label, Long value) {
        this.label = label;
        this.value = value;
    }
}
