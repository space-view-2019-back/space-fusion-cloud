package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BTle;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2022-09-02
 */
public interface BTleMapper extends BaseMapper<BTle> {

    List<BTle> getLastNewTle(@Param("satIdList") List<Long> satIdList);
}
