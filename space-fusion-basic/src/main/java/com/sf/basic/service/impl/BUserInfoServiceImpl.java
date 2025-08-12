package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.basic.model.entity.BUserInfo;
import com.sf.basic.dao.mapper.BUserInfoMapper;
import com.sf.core.model.vo.user.UserInfoVO;
import com.sf.basic.service.IBUserInfoService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 员工信息表，记录岗位、学历、职称、籍贯等信息 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-08-12
 */
@Service
public class BUserInfoServiceImpl extends ServiceImpl<BUserInfoMapper, BUserInfo> implements IBUserInfoService {

    @Override
    public CommonResponse<Map<Long, UserInfoVO>> getExtUserInfoMap(List<Long> userIds) {
        List<BUserInfo> userInfoList = this.lambdaQuery().in(CollectionUtil.isNotEmpty(userIds), BUserInfo::getUserId, userIds).list();
        if(CollectionUtil.isEmpty(userInfoList)){
            return CommonResponse.success(new HashMap<>());
        }
        // 转成key=userId value=UserInfoVO map
        Map<Long, UserInfoVO> extUserInfoMap = userInfoList.stream().map(bUserInfo -> {
            UserInfoVO userInfoVO = new UserInfoVO();
            BeanUtils.copyProperties(bUserInfo, userInfoVO);
            return userInfoVO;
        }).collect(HashMap::new, (k, v) -> k.put(v.getUserId(), v), HashMap::putAll);
        return CommonResponse.success(extUserInfoMap);
    }
}
