package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.data.QueryAisHistoryDto;
import com.ht.cloud.model.entity.BAisHistory;

import java.io.File;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-08-01
 */
public interface IBAisHistoryService extends IService<BAisHistory> {

    void pushOhx(BAisHistory ohxHistory, File aisFile);

    Page<BAisHistory> listPage(QueryAisHistoryDto queryDto);

}
