package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.dto.ding.QueryDingBootDTO;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.ding.DingBootVo;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2025-02-13
 */
public interface BDingTalkRobotMapper extends BaseMapper<BDingTalkRobot> {

    List<DingBootVo> list(QueryDingBootDTO dingBootDTO);

}
