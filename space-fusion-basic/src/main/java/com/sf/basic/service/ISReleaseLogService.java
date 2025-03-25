package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.entity.SReleaseLog;
import com.sf.basic.model.dto.release.QueryReleaseLogDTO;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-08-01
 */
public interface ISReleaseLogService extends IService<SReleaseLog> {

    Page<SReleaseLog> listPage(QueryReleaseLogDTO dto);
}
