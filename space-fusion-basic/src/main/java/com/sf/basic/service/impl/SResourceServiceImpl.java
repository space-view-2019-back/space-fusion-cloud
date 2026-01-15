package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.dao.mapper.SResourceMapper;
import com.sf.basic.model.dto.menu.ResourceMenuDTO;
import com.sf.basic.model.entity.RTeamPermission;
import com.sf.basic.model.entity.SResource;
import com.sf.basic.model.enums.ResourceRelateTypeEnum;
import com.sf.basic.model.enums.ResourceTypeEnum;
import com.sf.basic.service.IBSystemService;
import com.sf.basic.service.ISResourceService;
import com.sf.basic.service.feign.SatBasicFeignService;
import com.sf.basic.utils.MenuUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.core.model.bo.sys.QuerySystemDTO;
import com.sf.core.model.vo.VueBigSelectVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-09-13
 */
@Slf4j
@Service
public class SResourceServiceImpl extends ServiceImpl<SResourceMapper, SResource> implements ISResourceService {

    @Autowired
    private SResourceMapper resourceMapper;

    @Autowired(required = false)
    private SatBasicFeignService satBasicFeignService;

    @Autowired
    private IBSystemService systemService;

    @Override
    public void replacePermissionCode(Long parenId, String oldCode, String newCode) {
        resourceMapper.replacePermissionCode(parenId, oldCode, newCode);
    }

    @Override
    public List<SResource> getDirList(QuerySystemDTO systemDTO) {
        return getSelectList(ResourceTypeEnum.DIRECTORY, systemDTO.getSystemId(), MenuUtil.DEF_PARENT_ID);
    }

    @Override
    public List<SResource> getMenuList(Long dirId) {
        return getSelectList(ResourceTypeEnum.MENU, null, dirId);
    }

    @Override
    public List<SResource> getResList(Long menuId) {
        return getSelectList(ResourceTypeEnum.BUTTON, null, menuId);
    }

    @Override
    public void validResource(SResource resource) {
        long count = lambdaQuery()
                .eq(SResource::getParentId, resource.getParentId())
                .eq(SResource::getSort, resource.getSort())
                .eq(SResource::getName, resource.getName())
                .eq(SResource::getSystemId, resource.getSystemId())
                .ne(ObjectUtil.isNotNull(resource.getId()), SResource::getId, resource.getId())
                .count();
        if (count > 0) {
            throw new InvalidParamException("sort错误");
        }
    }

    @Override
    public void updateMoveSort(Long parentId, Integer startSort, Integer endSort, Boolean moveDown) {
        resourceMapper.updateMoveSort(parentId, startSort, endSort, moveDown);
    }

    public List<SResource> getSelectList(ResourceTypeEnum resType, Long systemId, Long parentId) {
        return lambdaQuery()
                .eq(ObjectUtil.isNotNull(systemId), SResource::getSystemId, systemId)
                .eq(SResource::getParentId, parentId)
                .eq(SResource::getType, resType)
                .orderByAsc(SResource::getSort)
                .list();
    }


    @Override
    public void transSystemPermission(PermissionHandleDto permissionHandleDto) {
        transAssignPermissionIng(permissionHandleDto, new HashMap<>());
    }

    @Override
    public void transAssignPermission(PermissionHandleDto permissionHandleDto, Map<Long, List<RTeamPermission>> teamPermissionMap) {
        if (CollectionUtil.isNotEmpty(teamPermissionMap)) {
            transAssignPermissionIng(permissionHandleDto, teamPermissionMap);
        }
    }

    public void transAssignPermissionIng(PermissionHandleDto permissionHandleDto, Map<Long, List<RTeamPermission>> teamPermissionMap) {
        Map<Long, List<SResource>> resourceGroupMap = lambdaQuery()
                .eq(SResource::getSystemId, permissionHandleDto.getSystemId())
                .list().stream().collect(Collectors.groupingBy(SResource::getParentId));
        Map<Long, String> satelliteMap = new HashMap<>();
        if(ResourceRelateTypeEnum.SATELLITE.equals( systemService.getById(permissionHandleDto.getSystemId()).getRelatedType())
                && ObjectUtil.isNotNull(satBasicFeignService)){
            satelliteMap = satBasicFeignService.satelliteNameMapping().getInfo();
        }
        putChildrenDetail(satelliteMap, permissionHandleDto, resourceGroupMap, MenuUtil.DEF_PARENT_ID, null, teamPermissionMap);
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> saveOrUpdateMenu(ResourceMenuDTO menuDTO) {
        SResource resource = menuDTO.tranEty();
        SResource parentRes = this.getById(menuDTO.getParentId());
        if (ObjectUtil.isEmpty(parentRes)) {
            return CommonResponse.error("parentId");
        }
        menuDTO.setSystemId(parentRes.getSystemId());
        this.validResource(resource);
        if (ObjectUtil.isNotNull(menuDTO.getId())) {
            SResource menuResource = this.getById(menuDTO.getId());
            if (!menuResource.getPermissionCode().equals(menuDTO.getPermissionCode())) {
                // 下级资源代号替换
                this.replacePermissionCode(menuDTO.getId(), menuResource.getPermissionCode() + StrUtil.COLON, menuDTO.getPermissionCode() + StrUtil.COLON);
            }
/*            if (!menuResource.getRelatedType().equals(menuDTO.getRelatedType())) {
                // 关联类型替换
                this.lambdaUpdate().set(SResource::getRelatedType, menuResource.getRelatedType()).eq(SResource::getParentId, menuDTO.getId()).update();
            }*/
            // 如果是relatedType变更
            if (!menuResource.getRelatedType().equals(menuDTO.getRelatedType())) {
                List<Long> allSubIdList = new ArrayList<>();
                // 获取下级
                List<SResource> subResourceList = this.lambdaQuery().eq(SResource::getParentId, menuDTO.getId()).list();
                // 获取下级的下级
                if(CollectionUtil.isNotEmpty(subResourceList)){
                    List<Long> subIdList = subResourceList.stream().map(SResource::getId).toList();
                    allSubIdList.addAll(subIdList);
                    List<SResource> subSubResourceList = this.lambdaQuery().in(SResource::getParentId, subIdList).list();
                    if(CollectionUtil.isNotEmpty(subSubResourceList)){
                        List<Long> subSubIdList = subSubResourceList.stream().map(SResource::getId).toList();
                        allSubIdList.addAll(subSubIdList);
                    }
                }
                if(CollectionUtil.isNotEmpty(allSubIdList)){
                    boolean update = this.lambdaUpdate().set(SResource::getRelatedType, menuDTO.getRelatedType()).in(SResource::getId, allSubIdList).update();
                    if(!update){
                        throw new InvalidParamException("更新下级资源关联类型失败");
                    }
                }
            }
        } else {
            resource.setId(IdUtil.getSnowflakeNextId());
            this.save(new SResource(resource.getId(), resource.getRelatedType(), resource.getSystemId()));
        }
        this.saveOrUpdate(resource);

        return CommonResponse.success(resource.getId());
    }

    private VueBigSelectVO makeRoot(SResource resource) {
        VueBigSelectVO vueSelectVO = new VueBigSelectVO(resource.getName(), resource.getId());
        vueSelectVO.setC(new ArrayList<>());
        return vueSelectVO;
    }



    public void putChildrenDetail(Map<Long, String> satelliteMap, PermissionHandleDto permissionHandleDto
            , Map<Long, List<SResource>> resourceGroupMap, Long parentId, VueBigSelectVO parentVo
            , Map<Long, List<RTeamPermission>> teamPermissionMap) {
        resourceGroupMap.getOrDefault(parentId, new ArrayList<>()).stream().sorted(Comparator.comparing(SResource::getSort)).forEach(resInfo -> {
            if (CollectionUtil.isEmpty(teamPermissionMap)
                    || teamPermissionMap.containsKey(resInfo.getId())) {
                VueBigSelectVO resVo = makeRoot(resInfo);
                teamPermissionMap.getOrDefault(resInfo.getId(), new ArrayList<>()).forEach(item -> {
                    resVo.putKey(item.getId());
                });
                switch (resInfo.getType()) {
                    case MENU, DIRECTORY -> {
                        if (resInfo.getType().equals(ResourceTypeEnum.DIRECTORY)) {
                            permissionHandleDto.addVo(resVo);
                        } else {
                            parentVo.getC().add(resVo);
                        }
                        putChildrenDetail(satelliteMap, permissionHandleDto, resourceGroupMap, resInfo.getId(), resVo, teamPermissionMap);
                    }
                    case BUTTON -> {
                        parentVo.getC().add(resVo);
                        if (ResourceRelateTypeEnum.SATELLITE.equals(resInfo.getRelatedType())) {
                            List<RTeamPermission> teamPermissionList = teamPermissionMap.get(resInfo.getId());
                            if (CollectionUtil.isEmpty(teamPermissionMap)) {
                                if(StrUtil.isBlank(resInfo.getPath())){
                                    log.error("{} 异常配置 {} ",parentVo.getL(),resInfo.getName());
                                }
                                satelliteMap.forEach((satId, satName) -> {
                                    resVo.getC().add(VueBigSelectVO.makeVo(satName, resVo.getV() + "@" + satId));
                                });
                            } else {
                                teamPermissionList.stream().forEach(teamPermission -> {
                                    if (ObjectUtil.isNull(teamPermission.getSatelliteId())) {
                                        resVo.putKey(teamPermission.getId());
                                    } else {
                                        resVo.getC().add(VueBigSelectVO.makeVo(satelliteMap.get(teamPermission.getSatelliteId())
                                                , resVo.getV() + "@" + teamPermission.getSatelliteId(), teamPermission.getId()));
                                    }
                                });
                            }
                            try{
                                resVo.getC().sort(Comparator.comparing(VueBigSelectVO::getL));
                            } catch (Exception e) {
                                throw new RuntimeException(e);
                            }
                        }
                    }
                }
            }
        });
    }

}
