package com.wfms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wfms.dto.user.QueryUserDTO;
import com.wfms.entity.SUser;

import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2023-01-03
 */
public interface ISUserService extends IService<SUser> {

    Page<SUser> listPage(QueryUserDTO query);

    Map<Long, SUser> getSelectUser(Set<Long> userIdSet);

    Map<Long, String> getUserMap();
}
