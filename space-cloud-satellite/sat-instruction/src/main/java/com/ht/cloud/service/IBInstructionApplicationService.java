package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QueryInsAppDto;
import com.ht.cloud.model.entity.BInstructionApplication;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2024-05-24
 */
public interface IBInstructionApplicationService extends IService<BInstructionApplication> {

    Page<BInstructionApplication> listPage(QueryInsAppDto queryInsAppDto);
}
