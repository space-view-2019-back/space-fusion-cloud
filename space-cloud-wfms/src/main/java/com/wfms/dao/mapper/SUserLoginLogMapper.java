package com.wfms.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wfms.entity.SUserLoginLog;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2023-01-28
 */
public interface SUserLoginLogMapper extends BaseMapper<SUserLoginLog> {

    @Select("<script> select max(id)  from s_user_login_log where user_id in" +
            "<foreach collection='userIds' item='id' open='(' separator=',' close=')'>" +
            " #{id}" +
            "</foreach> " +
            "group by user_id" +
            "</script>")
    List<Long> getLastLoginLog(@Param("userIds") List<Long> userIds);
}
