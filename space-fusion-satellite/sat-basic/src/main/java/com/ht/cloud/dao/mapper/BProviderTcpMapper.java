package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BProviderTcp;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-16
 */
public interface BProviderTcpMapper extends BaseMapper<BProviderTcp> {

    @Select("SELECT DISTINCT provider_id,satellite_id FROM b_provider_tcp WHERE is_test = false and provider_id = #{providerId}")
    List<BProviderTcp> queryTestFalse(Long providerId);

    @Select("SELECT DISTINCT provider_id,satellite_id FROM b_provider_tcp WHERE is_test = true and provider_id = #{providerId}")
    List<BProviderTcp> queryTestTrue(Long providerId);
}
