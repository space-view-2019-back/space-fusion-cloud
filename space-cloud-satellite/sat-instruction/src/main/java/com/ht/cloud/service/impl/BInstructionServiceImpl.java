package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BInstructionMapper;
import com.ht.cloud.model.bo.instruction.InstructionFactory;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.vo.InstructionListVo;
import com.ht.cloud.service.IBInstructionService;
import com.sf.core.utils.AESUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author LJH
 * @since 2021-04-26
 */
@Service
public class BInstructionServiceImpl extends ServiceImpl<BInstructionMapper, BInstruction> implements IBInstructionService {

    @Autowired
    private BInstructionMapper instructionMapper;

    @Override
    public String generateInstruction(Long satelliteId, String content, Integer insType) {
        InstructionFactory instructionFactory = new InstructionFactory(satelliteId);
        InstructionTypeEnum insTypeEnum = InstructionTypeEnum.getEnum(insType);
        switch (insTypeEnum) {
            // 直接指令,先解密
            case DIRECT_INSTRUCTION:
                content = AESUtil.decrypt(content);
                return instructionFactory.generateDirectInstructionFrame(content);
            // 间接指令
            case INDIRECT_INSTRUCTION:
                return instructionFactory.generateIndirectInstructionFrame(content);
            // 程控数据块  程控指令块
            case PROGRAM_CONTROL_INSTRUCTION_BLOCK:
            case PROGRAM_CONTROL_DATA_BLOCK:
                return instructionFactory.generateRemoteControlFrame(content);
            default:
                break;
        }
        return null;
    }

    /**
     * @param satelliteDTO
     * @return
     */
    @Override
    public List<InstructionListVo> listIns(QuerySatelliteDTO satelliteDTO) {
        return instructionMapper.listIns(satelliteDTO);
    }

}
