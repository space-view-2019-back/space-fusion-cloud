package com.wfms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wfms.dto.work.WorkTypeDTO;
import com.wfms.entity.BWorkType;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2024-02-27
 */
public interface IBWorkTypeService extends IService<BWorkType> {

    Integer calcSort(WorkTypeDTO dto);

    List<BWorkType> getModelProject(String modelProject);

    List<BWorkType> getShowType(Long userID, String modelProject);

    void updateLevelSort(BWorkType swapEntity, Integer oldSort, boolean hasTopNode, boolean moveUp);

    List<BWorkType> getPathWorkType(Set<Long> workTimeIds);

    List<Long> queryDetailNodes(Long id);
}
