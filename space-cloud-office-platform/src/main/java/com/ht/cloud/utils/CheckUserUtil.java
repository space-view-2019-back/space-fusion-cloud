package com.ht.cloud.utils;

import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CheckUserUtil {
    public static CommonResponse<Object> checkUserExist(List<Long> userIds, Map<Long, UserBasicInfoVo> userBasicInfoVoMap, String businessName) {
        // 校验不能重复
        if(userIds.size() != userIds.stream().distinct().count()){
            return CommonResponse.validateError(businessName + "用户ID重复，请检查");
        }

        List<Long> exist = userIds.stream()
                .filter(id -> !userBasicInfoVoMap.containsKey(id))
                .collect(Collectors.toList());
        if (!exist.isEmpty()) {
            return CommonResponse.validateError(businessName + "用户ID不存在：" + exist);
        }
        return CommonResponse.success();
    }

    public static CommonResponse<Object> checkUserExist(Long userId, Map<Long, UserBasicInfoVo> userBasicInfoVoMap, String businessName) {
        if(!userBasicInfoVoMap.containsKey(userId)){
            return CommonResponse.validateError(businessName + "用户ID不存在：" + userId);
        }
        return CommonResponse.success();
    }
}
