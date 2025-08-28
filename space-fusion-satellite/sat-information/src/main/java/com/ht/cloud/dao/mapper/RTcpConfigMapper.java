package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.entity.RTcpConfig;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2025-02-06
 */
public interface RTcpConfigMapper extends BaseMapper<RTcpConfig> {


    @Select("select * from r_tcp_config where tcp_id = #{tcpId}")
    List<RTcpConfig> selectByTcpId(@Param("tcpId") Long tcpId);
}
