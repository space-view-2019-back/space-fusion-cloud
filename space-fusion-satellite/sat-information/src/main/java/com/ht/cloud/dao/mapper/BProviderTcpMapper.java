package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.dto.tcp.QueryTcpListDTO;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.vo.tcp.ProviderTcpVo;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2021-05-24
 */
public interface BProviderTcpMapper extends BaseMapper<BProviderTcp> {


    List<BProviderTcp> queryProviderTcp(@Param("providerId") Long providerId, @Param("satelliteId") Long satelliteId,
                                        @Param("type") ProviderTcpTypeEnum type, @Param("isTest") Boolean isTest);


    List<ProviderTcpVo> queryTcpSatellite(QueryTcpListDTO queryTcpListDTO);
}
