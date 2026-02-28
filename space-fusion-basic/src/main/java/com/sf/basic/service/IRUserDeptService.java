package com.sf.basic.service;

import com.sf.basic.model.entity.RUserDept;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.vo.user.SysUserDeptVO;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-08-14
 */
public interface IRUserDeptService extends IService<RUserDept> {
    List<SysUserDeptVO> getUserListDept(List<Long> userIdList);
}
