package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.vo.param.HandleParamVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-09
 */
public interface BParamMapper extends BaseMapper<BParam> {

    IPage<BParam> queryBySatellites(Page<BParam> page, List<Long> satelliteIds);

    List<HandleParamVo> getHandleParamList(Long pkgId);

    void batchUpdateParams(@Param("dataList") List<HandleParamVo> handleParamVoList);
}
