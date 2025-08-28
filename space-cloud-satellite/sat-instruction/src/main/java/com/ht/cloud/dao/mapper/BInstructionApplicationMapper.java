package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.QueryInsAppDto;
import com.ht.cloud.model.entity.BInstructionApplication;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2024-05-24
 */
public interface BInstructionApplicationMapper extends BaseMapper<BInstructionApplication> {

    Page<BInstructionApplication> listPage(@Param("query") QueryInsAppDto queryInsAppDto);
}
