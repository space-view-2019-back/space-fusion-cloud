package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.RAuthRangeMapper;
import com.ht.cloud.model.dto.auth.QueryAuthRangeDto;
import com.ht.cloud.model.entity.RAuthRange;
import com.ht.cloud.model.vo.auth.AuthRangeVo;
import com.ht.cloud.service.IRAuthRangeService;
import com.ht.cloud.utils.CommonUtil;
import com.sf.core.model.vo.VueSelectVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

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

    @Override
    public List<VueSelectVO> queryEditList(QueryAuthRangeDto authRangeDto, Long loginId) {
        return authRangeMapper.queryEditList(authRangeDto, loginId);
    }


    @Override
    public List<AuthRangeVo> queryList(QueryAuthRangeDto authRangeDto, Long loginId) {
        // List<String> teamIdList = teamMemberService.getMemberTeamIdList(loginId, authRangeDto.getSatelliteId())
        //         .stream().map(CommonUtil::getSatelliteReg).toList();
        // return authRangeMapper.queryList(authRangeDto, loginId, teamIdList);
        return new ArrayList<>();
    }

}
