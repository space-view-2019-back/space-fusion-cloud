package com.sf.basic.dao.mapper;

import com.sf.basic.model.entity.BSystem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.basic.model.vo.system.SystemVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2025-02-20
 */
public interface BSystemMapper extends BaseMapper<BSystem> {

    List<SystemVo> assignList(@Param("systems") Set<Long> systems ,@Param("pubFlag") boolean pubFlag);

    List<BSystem> queryAll();

    List<SystemVo> adminList(Set<String> adminSystemSet);
}
