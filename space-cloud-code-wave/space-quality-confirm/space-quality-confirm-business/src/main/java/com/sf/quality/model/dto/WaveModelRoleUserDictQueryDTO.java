package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.entity.RWaveModelUserRole;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 型号角色用户字典查询请求DTO
 *
 * @author system
 * @since 2025-11-24
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WaveModelRoleUserDictQueryDTO extends Page<RWaveModelUserRole> {

    /**
     * 是否需要所有数据（包含已删除和离职用户）
     */
    private Boolean needAllData = false;
}

