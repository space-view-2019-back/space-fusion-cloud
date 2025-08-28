package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BFileHistory;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2022-01-27
 */
public interface IBFileHistoryService extends IService<BFileHistory> {

    void scanFtpFile();
}
