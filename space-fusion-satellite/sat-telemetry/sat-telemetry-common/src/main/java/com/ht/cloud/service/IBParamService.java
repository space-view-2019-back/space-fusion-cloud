package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BParam;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-23
 */
public interface IBParamService extends IService<BParam> {
    List<BParam> listParamByCondition(BParam param);

    void dropRoleParam(List<Long> paramIdList);

    void dropUserParam(List<Long> paramIdList);
}
