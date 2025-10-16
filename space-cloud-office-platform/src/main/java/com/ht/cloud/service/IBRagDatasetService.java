package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.rag.QueryRagDatasetDTO;
import com.ht.cloud.model.dto.rag.QueryRagUserViewDatasetDTO;
import com.ht.cloud.model.dto.rag.SaveRagDatasetDTO;
import com.ht.cloud.model.entity.BRagDataset;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.rag.BRagDatasetPageVo;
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

    CommonResponse<Page<BRagDatasetPageVo>> listPage(QueryRagDatasetDTO queryRagDatasetDTO);

    void decrFileNum(Long id, Integer increment);

    boolean isDatasetInitialized(String datasetOutId);

    List<BRagDataset> userViewDatasetList(QueryRagUserViewDatasetDTO queryDto);

    void validEdit(BRagDataset ragDatasetOld, Long loginId, boolean commonUser);

}
