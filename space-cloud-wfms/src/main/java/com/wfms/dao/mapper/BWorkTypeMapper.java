package com.wfms.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wfms.dto.work.WorkTypeDTO;
import com.wfms.entity.BWorkType;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author wh
 * @since 2024-02-27
 */
public interface BWorkTypeMapper extends BaseMapper<BWorkType> {

    Integer calcSort(WorkTypeDTO dto);

    List<BWorkType> getModelProject(@Param("modelProject") String modelProject);

    List<BWorkType> getShowType(@Param("userID") Long userID, @Param("modelProject") String modelProject);

    void updateLevelSort(@Param("swapEntity") BWorkType swapEntity, @Param("oldSort") Integer oldSort, @Param("hasTopNode") boolean hasTopNode, @Param("moveUp") boolean moveUp);

    List<BWorkType> getPathWorkType(@Param("workTimeIds") Set<Long> workTimeIds);

    List<Long> queryDetailNodes(@Param("id") Long id);
}
