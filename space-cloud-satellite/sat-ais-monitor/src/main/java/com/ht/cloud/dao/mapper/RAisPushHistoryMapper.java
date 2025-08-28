package com.ht.cloud.dao.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.dto.push.AisPushTotalDetailDto;
import com.ht.cloud.model.dto.push.AisPushTotalDto;
import com.ht.cloud.model.entity.RAisPushHistory;
import com.ht.cloud.model.vo.AisPushTotalDetailVo;
import com.ht.cloud.model.vo.AisPushTotalVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-08-01
 */
@DS("sat-db")
public interface RAisPushHistoryMapper extends BaseMapper<RAisPushHistory> {

    List<AisPushTotalVo> cxwTotal(@Param("query") AisPushTotalDto totalDto);

    List<AisPushTotalDetailVo> cxwTotalDetail(@Param("query") AisPushTotalDetailDto totalDto);

}
