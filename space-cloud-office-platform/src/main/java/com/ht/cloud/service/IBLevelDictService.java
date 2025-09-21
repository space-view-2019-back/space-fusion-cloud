package com.ht.cloud.service;

import com.ht.cloud.enums.LevelDictTypeEnum;
import com.ht.cloud.model.dto.ld.SaveLevelDictDTO;
import com.ht.cloud.model.entity.BLevelDict;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-05
 */
public interface IBLevelDictService extends IService<BLevelDict> {

    Integer calcSort(SaveLevelDictDTO dto);

    List<Long> queryDetailNodes(Long id);

    Set<Long> allDictId(LevelDictTypeEnum dictType);

    Map<String,Long> dictMap(LevelDictTypeEnum dictType,boolean dsKey);

    void updateLevelSort(BLevelDict swapEntity, Integer oldSort, boolean hasTopNode, boolean moveUp);
}
