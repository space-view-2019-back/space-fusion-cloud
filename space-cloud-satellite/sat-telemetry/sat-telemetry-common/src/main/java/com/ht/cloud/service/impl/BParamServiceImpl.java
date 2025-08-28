package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BParamMapper;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.service.IBParamService;
import com.sf.core.utils.StrUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-23
 */
@Service
public class BParamServiceImpl extends ServiceImpl<BParamMapper, BParam> implements IBParamService {

    @Autowired
    private BParamMapper paramMapper;

    /**
     * 根据卫星id获取所有的参数
     *
     * @param param 参数信息
     * @return 参数list
     */
    @Override
    public List<BParam> listParamByCondition(BParam param) {
        LambdaQueryWrapper<BParam> lambdaQuery = Wrappers.lambdaQuery(BParam.class);
        Long id = param.getId();
        String paraCode = param.getParaCode();
        String paraName = param.getParaName();
        Long satelliteId = param.getSatelliteId();

        lambdaQuery.eq(null != id, BParam::getId, id)
                .likeRight(StrUtil.isNotBlank(paraCode), BParam::getParaCode, paraCode)
                .like(StrUtil.isNotBlank(paraName), BParam::getParaName, paraName)
                .eq(null != satelliteId, BParam::getSatelliteId, satelliteId)
                .orderByAsc(BParam::getParaCode);
        return this.list(lambdaQuery);
    }

    @Override
    public void dropRoleParam(List<Long> paramIdList) {
        paramMapper.dropRoleParam(paramIdList);
    }

    @Override
    public void dropUserParam(List<Long> paramIdList) {
        paramMapper.dropUserParam(paramIdList);
    }
}
