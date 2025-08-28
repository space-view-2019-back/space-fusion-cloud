package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BTaskData;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2022-03-22
 */
public interface BTaskDataMapper extends BaseMapper<BTaskData> {

    @Select("select * from b_task_data ${ew.customSqlSegment}")
    IPage<BTaskData> listPaging(Page<BTaskData> page, @Param(Constants.WRAPPER) LambdaQueryWrapper<BTaskData> wrapper);

    LocalDateTime getFrameInsertTime(@Param("taskType") Integer taskType, @Param("taskId") Long taskId);
}
