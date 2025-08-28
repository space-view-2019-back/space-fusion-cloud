package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BParamMapper;
import com.ht.cloud.forest.ait.client.AitApiClient;
import com.ht.cloud.forest.ait.model.response.AuthSatellitePackageResponse;
import com.ht.cloud.forest.ait.model.response.AuthSatelliteParamResponse;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.vo.param.HandleParamVo;
import com.ht.cloud.service.IBParamService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.core.model.vo.VueBigSelectVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-09
 */
@Service
public class BParamServiceImpl extends ServiceImpl<BParamMapper, BParam> implements IBParamService {

    @Autowired
    private BParamMapper paramMapper;


    @Override
    public IPage<BParam> queryBySatellites(Page<BParam> page, List<Long> satelliteIds) {
        return paramMapper.queryBySatellites(page, satelliteIds);
    }

    @Override
    public VueBigSelectVO getParamVo(Long dataId) {
        return makeVo(ServiceUtil.instance.getParamMap().get(dataId));
    }

    private VueBigSelectVO makeVo(BParam bParam) {
        return VueBigSelectVO.makeDtl(bParam.showCode(), bParam.getId(), bParam.getPkgId());
    }

    @Override
    public void appendSatelliteParamPermission(PermissionHandleDto permissionHandleDto, Long dataId) {
        ServiceUtil.instance.getSatellitePackageMap().get(dataId).forEach(bPackage -> {
            appendPackagePermission(permissionHandleDto, bPackage.getId());
        });
    }



    @Override
    public VueBigSelectVO appendPackagePermission(PermissionHandleDto permissionHandleDto, Long dataId) {
        BPackage bPackage = ServiceUtil.instance.getPackageMap().get(dataId);
        VueBigSelectVO pkgVo = makeVo(bPackage);
        ServiceUtil.instance.getPackageParamMap().get(bPackage.getId()).forEach(bParam -> {
            VueBigSelectVO paramVo = makeVo(bParam);
            pkgVo.getC().add(paramVo);
        });
        permissionHandleDto.addVo(pkgVo);
        return pkgVo;
    }

    @Override
    public List<HandleParamVo> getHandleParamList(Long pkgId) {
        return paramMapper.getHandleParamList(pkgId);
    }

    @Override
    public void batchUpdateParams(List<HandleParamVo> handleParamVoList) {
        paramMapper.batchUpdateParams(handleParamVoList);
    }

    private VueBigSelectVO makeVo(BPackage bPackage) {
        return VueBigSelectVO.makeDtl(bPackage.showCode(), bPackage.getId());
    }

//     public VueBigSelectVO getVo(BPackage bPackage) {
//         String dataId = bPackage.getId().toString();
//         if (!bigSelectVOMap.containsKey(dataId)) {
//             return VueBigSelectVO.makeRoot(bPackage);
//         }
//         return bigSelectVOMap.get(dataId);
//     }
    //
    // public VueBigSelectVO getVo(BInstructionGroup instructionGroup) {
    //     String dataId = instructionGroup.getId().toString();
    //     if (!bigSelectVOMap.containsKey(dataId)) {
    //         return VueBigSelectVO.makeRoot(instructionGroup);
    //     }
    //     return bigSelectVOMap.get(dataId);
    // }


}
