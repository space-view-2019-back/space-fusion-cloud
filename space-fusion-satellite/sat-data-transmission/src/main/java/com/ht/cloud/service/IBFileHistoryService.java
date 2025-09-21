package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BFileHistory;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-09-01
 */
public interface IBFileHistoryService extends IService<BFileHistory> {

    void scanFtpFile();

    void clearFtpFileLock();
}
