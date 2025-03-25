package com.sf.basic.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.release.QueryReleaseLogDTO;
import com.sf.basic.model.entity.SReleaseLog;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2022-08-01
 */
public interface SReleaseLogMapper extends BaseMapper<SReleaseLog> {

    @Select("<script> select * from s_release_log " +
            "<where> <if test='query.title != null'>  and title like '%' || #{query.title} ||'%'  </if> " +
            "<if test='query.content != null'> and  content like '%' || #{query.content} ||'%'  </if>" +
            "</where> order by update_time desc" +
            "</script>")
    Page<SReleaseLog> listPage(@Param("query") QueryReleaseLogDTO dto);
}
