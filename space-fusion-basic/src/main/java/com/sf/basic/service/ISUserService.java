package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.dto.user.QueryRosterUserDTO;
import com.sf.basic.model.dto.user.UserChangePositionDTO;
import com.sf.basic.model.entity.RUserDept;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.dto.user.CheckAccountDTO;
import com.sf.basic.model.dto.user.QueryUserDTO;
import com.sf.basic.model.vo.user.RosterSUserVo;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;

import java.util.Collection;
import java.util.List;
import java.util.Map;


public interface ISUserService extends IService<SUser> {

    List<SUser> queryList(QueryUserDTO query);

    List<RosterSUserVo> queryRosterList(QueryRosterUserDTO query);

    List<String> getSourceList();

    /**
     * 刷新用户Redis权限
     *
     * @param user
     */
    void refreshPermission(SUser user);

    void refreshPermission(Long userId);

    /**
     * 获取用户权限详情（菜单+卫星），卫星权限仅运管(sat)环境返回
     */
    Map<String, Object> getUserPermissions(Long userId);

    Map<Long, UserBasicInfoVo> basicInfoMap(Collection<?> userColl);

    Map<String, Long> basicHrInfoMap();

    Map<Long, UserBasicInfoVo> basicInfoMap(Collection<?> userColl, boolean showMobile);

    Map<Long, UserBasicInfoVo> basicInfoMapAll(Collection<?> userColl);

    boolean checkAccount(CheckAccountDTO checkAccountDTO);

    void batchUpdateUser(List<SUser> batchUpdateUser);

    Map<String, Long> basicInfoMap();

    List<UserBasicInfoVo> userListAll();

    void updateDeptRootId(List<RUserDept> userDeptList);

    CommonResponse<?> batchChangePosition(UserChangePositionDTO userChangePositionDTO);

    Map<String, UserBasicInfoVo> getNameMapping(OfficeStatusEnum officeStatus);

    List<SUser> queryOnlineNearUser(String currentMonth, String lastMonth);
}



