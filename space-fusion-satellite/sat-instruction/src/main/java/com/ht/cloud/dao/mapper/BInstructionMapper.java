package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.vo.InstructionListVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author LJH
 * @since 2021-04-26
 */
public interface BInstructionMapper extends BaseMapper<BInstruction> {

    List<InstructionListVo> listIns(QuerySatelliteDTO satelliteDTO);

}
