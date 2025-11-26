package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BInstructionGroup;

import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wang
 * @since 2023-03-13
 */
public interface IBInstructionGroupService extends IService<BInstructionGroup> {

    Map<Long, String> getGroupMap(Set<Long> insIdSet);
}
