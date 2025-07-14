package com.wfms.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wfms.entity.SProcessNodeLog;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
public interface SProcessNodeLogMapper extends BaseMapper<SProcessNodeLog> {

    @Select("<script> DELETE from s_process_node_log where id in(select max(id) from s_process_node_log where node_id in " +
            "<foreach collection='removeLogsList' item='id' open='(' separator=',' close=')'>" +
            " #{id}" +
            "</foreach> " +
            "group by node_id)" +
            "</script>")
    void batchRemoveLog(@Param("removeLogsList") List<Long> removeLogsList);

}
