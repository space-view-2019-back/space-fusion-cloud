package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.dto.ld.SaveLevelDictDTO;
import com.ht.cloud.model.entity.BLevelDict;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-05
 */
public interface BLevelDictMapper extends BaseMapper<BLevelDict> {

    Integer calcSort(SaveLevelDictDTO dto);

    List<Long> queryDetailNodes(@Param("id") Long id);


    void updateLevelSort(@Param("swapEntity") BLevelDict swapEntity, @Param("oldSort") Integer oldSort, @Param("hasTopNode") boolean hasTopNode, @Param("moveUp") boolean moveUp);
}
