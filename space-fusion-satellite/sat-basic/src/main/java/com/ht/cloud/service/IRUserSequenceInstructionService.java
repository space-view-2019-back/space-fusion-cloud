package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.RUserSequenceInstruction;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-02-22
 */
public interface IRUserSequenceInstructionService extends IService<RUserSequenceInstruction> {

    void removeUserSequenceInstruction(Long sequenceId);

}
