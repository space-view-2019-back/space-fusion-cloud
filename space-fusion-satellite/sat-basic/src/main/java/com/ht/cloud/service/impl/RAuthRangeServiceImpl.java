package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.RAuthRangeMapper;
import com.ht.cloud.model.dto.auth.QueryAuthRangeDto;
import com.ht.cloud.model.entity.RAuthRange;
import com.ht.cloud.model.vo.auth.AuthRangeVo;
import com.ht.cloud.service.IRAuthRangeService;
import com.ht.cloud.utils.CommonUtil;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-11-14
 */
@Service
public class RAuthRangeServiceImpl extends ServiceImpl<RAuthRangeMapper, RAuthRange> implements IRAuthRangeService {

    @Autowired
    private RAuthRangeMapper authRangeMapper;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    public List<VueSelectVO> queryEditList(QueryAuthRangeDto authRangeDto, Long loginId) {
        return authRangeMapper.queryEditList(authRangeDto, loginId);
    }


    @Override
    public List<AuthRangeVo> queryList(QueryAuthRangeDto authRangeDto, Long loginId) {
         List<String> teamIdList = new ArrayList<>();

        List<AuthRangeVo> authRangeVoList = authRangeMapper.queryList(authRangeDto, loginId, teamIdList);
        if(CollectionUtil.isNotEmpty(authRangeVoList)){
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap =  spaceFusionBasicFeignService.userBasicMap().getInfo();
            authRangeVoList.forEach(item -> {
                UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(item.getCreateAt());
                item.setCreateUser(userBasicInfoVo != null ? userBasicInfoVo.getNickname() : "");
            });
        }
        return authRangeVoList;
    }

}
