package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.dto.QueryModelPage;
import com.ht.cloud.model.entity.BModel;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-07-14
 */
public interface BModelMapper extends BaseMapper<BModel> {

    List<BModel> listPage(QueryModelPage query);
}
