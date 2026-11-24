package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.SSatelliteErrorMonitorLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2026-11-03
 */
public interface SSatelliteErrorMonitorLogMapper extends BaseMapper<SSatelliteErrorMonitorLog> {

    /**
     * 原生SQL保存卫星异常参数监视记录
     *
     * @param log 监视记录
     * @return 影响行数
     */
    @Insert("""
            insert into public.s_satellite_error_monitor_log
            (id, satellite_id, param_info, monitor_result, create_at, prompt)
            values (#{log.id}, #{log.satelliteId}, #{log.paramInfo}, #{log.monitorResult}, #{log.createAt}, #{log.prompt})
            """)
    int insertErrorMonitorLog(@Param("log") SSatelliteErrorMonitorLog log);
}
