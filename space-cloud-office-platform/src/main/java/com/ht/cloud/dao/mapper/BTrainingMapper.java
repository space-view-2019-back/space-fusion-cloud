package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.training.QueryTrainingDTO;
import com.ht.cloud.model.entity.BTraining;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-26
 */
public interface BTrainingMapper extends BaseMapper<BTraining> {

    Page<BTraining> listPage(QueryTrainingDTO queryDto);
}
