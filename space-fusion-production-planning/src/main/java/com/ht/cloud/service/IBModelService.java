package com.ht.cloud.service;

import com.ht.cloud.model.dto.QueryModelPage;
import com.ht.cloud.model.entity.BModel;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Map;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-07-14
 */
public interface IBModelService extends IService<BModel> {

    List<BModel> listPage(@Valid QueryModelPage query);

    Map<String, Long> modelCodeMap();
}
