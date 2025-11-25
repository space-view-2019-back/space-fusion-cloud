package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.entity.RWaveModelRoleUser;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 型号角色绑定用户ID列表查询请求DTO
 *
 * @author system
 * @since 2025-11-25
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WaveModelRoleUserListQueryDTO extends Page<RWaveModelRoleUser> {

    /**
     * 型号角色绑定ID（必填）
     */
    @NotNull(message = "型号角色绑定ID不能为空")
    private Long modelRoleId;

    /**
     * 是否需要所有数据（包括已删除的和离职用户）
     * true: 查询所有数据（包括已删除和离职用户）
     * false: 只查询未删除的数据且过滤离职用户
     */
    private Boolean needAllData = false;
}

