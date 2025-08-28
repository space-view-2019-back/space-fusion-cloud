package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BImagingTask;
import org.apache.ibatis.annotations.*;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-09-16
 */
public interface BImagingTaskMapper extends BaseMapper<BImagingTask> {

    @Results({
            /* 关联查询任务卫星 */
            @Result(column = "satellite_id", property = "satelliteId"),
            @Result(column = "satellite_id", property = "satellite",
                    one = @One(select = "com.ht.cloud.dao.mapper.BSatelliteMapper.selectById")),
            /* 关联查询测控圈次 */
            @Result(column = "telemetry_plan_id", property = "telemetryPlanId"),
            @Result(column = "telemetry_plan_id", property = "telemetryPlan",
                    one = @One(select = "com.ht.cloud.dao.mapper.BTelemetryPlanMapper.selectById"))
    })
    @Select("select * from b_imaging_task ${ew.customSqlSegment}")
    IPage<BImagingTask> listPaging(Page<BImagingTask> page, @Param(Constants.WRAPPER) LambdaQueryWrapper<BImagingTask> wrapper);
}
