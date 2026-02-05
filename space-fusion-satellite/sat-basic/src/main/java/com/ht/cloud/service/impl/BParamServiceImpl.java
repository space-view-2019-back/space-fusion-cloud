package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BParamMapper;
import com.ht.cloud.model.dto.auth.QueryAuthParamDTO;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.vo.param.HandleParamVo;
import com.ht.cloud.service.IBParamService;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.core.model.vo.VueBigSelectVO;
import lombok.extern.slf4j.Slf4j;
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
 * @author JiachengLai
 * @since 2021-04-09
 */
@Slf4j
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
    public void appendSatelliteParamPermission(PermissionHandleDto permissionHandleDto, QueryAuthParamDTO satelliteDTO, Long dataId) {
        ServiceUtil.instance.getSatellitePackageMap().getOrDefault(dataId, new ArrayList<>()).forEach(bPackage -> {
            appendPackagePermission(permissionHandleDto, satelliteDTO, bPackage.getId());
        });
    }

    public VueBigSelectVO appendPackagePermission(PermissionHandleDto permissionHandleDto, QueryAuthParamDTO satelliteDTO, Long dataId) {
        BPackage bPackage = ServiceUtil.instance.getPackageMap().get(dataId);
        VueBigSelectVO pkgVo = makeVo(bPackage);
        if (!satelliteDTO.isOnlyPackage()) {
            List<BParam> paramList = ServiceUtil.instance.getPackageParamMap().get(bPackage.getId());
            if(CollectionUtil.isEmpty(paramList)){
                log.error("未匹配到遥测参数 {}",bPackage.getId());
                return pkgVo;
            }
            paramList.forEach(bParam -> {
                VueBigSelectVO paramVo = makeVo(bParam);
                if(satelliteDTO.isShowDesc()){
                    paramVo.setK(bParam.getProcDesc());
                }
                pkgVo.getC().add(paramVo);
            });
            permissionHandleDto.addVo(pkgVo);
        }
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
