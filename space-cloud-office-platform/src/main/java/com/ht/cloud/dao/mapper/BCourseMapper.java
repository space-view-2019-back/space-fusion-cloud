package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.course.QueryCourseDTO;
import com.ht.cloud.model.entity.BCourse;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-26
 */
public interface BCourseMapper extends BaseMapper<BCourse> {

    Page<BCourse> listPage(QueryCourseDTO queryDto);
}
