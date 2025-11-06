package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.version.DataVersionQueryDTO;
import com.sf.biz.model.entity.BDataVersion;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.vo.version.DataVersionQueryVO;
import jakarta.validation.Valid;

import java.util.Map;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-10-21
 */
public interface IBDataVersionService extends IService<BDataVersion> {

    void removeData(String tableName, Long dataId);

    void rollbackData(Long versionId, String tableName, Long dataId, Map<String, String> changeDataMap);

    BDataVersion getLast(Long dataId);

    Page<DataVersionQueryVO> listPage(@Valid DataVersionQueryDTO queryDTO);

    DataVersionQueryVO detail(Long dataId);
}
