package com.ht.cloud.service;

import com.ht.cloud.model.dto.rag.SaveRagDatasetDTO;
import com.ht.cloud.model.entity.BRagDataset;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;

import java.util.List;

/**
 * <p>
 * 知识库主表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
public interface IBRagDatasetService extends IService<BRagDataset> {

    CommonResponse<?> save(SaveRagDatasetDTO saveRagDatasetDTO);

    CommonResponse<?> deleteData(List<Long> ids);
}
