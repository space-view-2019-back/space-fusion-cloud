package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.RUserSequenceInstructionMapper;
import com.ht.cloud.model.entity.RUserSequenceInstruction;
import com.ht.cloud.service.IRUserSequenceInstructionService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-02-22
 */
@Service
public class RUserSequenceInstructionServiceImpl extends ServiceImpl<RUserSequenceInstructionMapper, RUserSequenceInstruction> implements IRUserSequenceInstructionService {

    /**
     * @param sequenceId
     */
    @Override
    public void removeUserSequenceInstruction(Long sequenceId) {
        lambdaUpdate().eq(RUserSequenceInstruction::getUserSequenceId, sequenceId).remove();
    }
}
