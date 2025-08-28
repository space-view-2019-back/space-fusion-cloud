package com.sf.basic.service;

import com.sf.basic.model.dto.user.UserInfoDTO;
import com.sf.basic.model.entity.BUserInfo;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.entity.BUserInfoEdu;
import com.sf.core.model.vo.user.UserInfoVO;
import com.sf.core.model.bo.CommonResponse;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 员工信息表，记录岗位、学历、职称、籍贯等信息 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-08-12
 */
public interface IBUserInfoService extends IService<BUserInfo> {

    CommonResponse<Map<Long, UserInfoVO>> getUserInfoMap(List<Long> userIds);

    CommonResponse<Object> saveOrUpdateData(UserInfoDTO userExtDTO);

    CommonResponse importExcelData(List<BUserInfo> validList, List<BUserInfoEdu> validEduList);
}
