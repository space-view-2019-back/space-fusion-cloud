package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.image.QueryParamImageDto;
import com.ht.cloud.model.entity.BParamImage;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2024-06-06
 */
public interface IBParamImageService extends IService<BParamImage> {

    /**
     * 分页查询参数成像图片列表
     */
    Page<BParamImage> listPage(QueryParamImageDto imageDto);

}
