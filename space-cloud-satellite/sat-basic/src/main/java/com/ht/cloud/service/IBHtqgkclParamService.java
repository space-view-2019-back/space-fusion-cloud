package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.htqgkcl.QueryHtqgkclParamDto;
import com.ht.cloud.model.entity.BHtqgkclParam;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2024-06-21
 */
public interface IBHtqgkclParamService extends IService<BHtqgkclParam> {

    Page<BHtqgkclParam> listPage(QueryHtqgkclParamDto dto);
}
