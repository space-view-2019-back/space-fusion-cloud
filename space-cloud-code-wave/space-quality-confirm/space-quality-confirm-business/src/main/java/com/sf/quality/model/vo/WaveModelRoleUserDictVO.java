package com.sf.quality.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 型号角色用户字典VO（第二层：用户）
 *
 * @author Wh
 * @since 2025-11-25
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class WaveModelRoleUserDictVO {

    /**
     * 字典标签（用户昵称）
     */
    private String label;

    /**
     * 字典值（用户ID）
     */
    private Long value;
}
