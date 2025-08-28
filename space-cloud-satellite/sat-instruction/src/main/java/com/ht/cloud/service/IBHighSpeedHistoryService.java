package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QueryHighInsAppDto;
import com.ht.cloud.model.entity.BHighSpeedHistory;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2024-06-27
 */
public interface IBHighSpeedHistoryService extends IService<BHighSpeedHistory> {

    Page<BHighSpeedHistory> listPage(QueryHighInsAppDto queryDto);
}
