package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.dto.auth.QueryAuthRangeDto;
import com.ht.cloud.model.entity.RAuthRange;
import com.ht.cloud.model.vo.auth.AuthRangeVo;
import com.sf.core.model.vo.VueSelectVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-11-14
 */
public interface RAuthRangeMapper extends BaseMapper<RAuthRange> {

    List<VueSelectVO> queryEditList(@Param("query") QueryAuthRangeDto authRangeDto, @Param("loginId") Long loginId);

    List<AuthRangeVo> queryList(@Param("query") QueryAuthRangeDto authRangeDto, @Param("loginId") Long loginId, @Param("deptIds") List<String> deptIds);
}
