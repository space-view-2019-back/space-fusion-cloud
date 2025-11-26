package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.vo.InstructionListVo;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author LJH
 * @since 2021-04-26
 */
public interface IBInstructionService extends IService<BInstruction> {

    String generateInstruction(Long satelliteId, String content, Integer insType);

    List<InstructionListVo> listIns(QuerySatelliteDTO satelliteDTO);

}
