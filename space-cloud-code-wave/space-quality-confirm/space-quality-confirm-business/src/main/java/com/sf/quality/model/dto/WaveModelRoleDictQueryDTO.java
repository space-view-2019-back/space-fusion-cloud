package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.entity.RWaveModelRole;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 型号绑定角色字典查询请求DTO
 *
 * @author system
 * @since 2025-11-25
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WaveModelRoleDictQueryDTO extends Page<RWaveModelRole> {

    /**
     * 型号ID
     */
    private Long modelId;

    /**
     * 是否需要所有数据（包括已删除的）
     * true: 查询所有数据（包括已删除）
     * false: 只查询未删除的数据
     */
    private Boolean needAllData = false;
}
