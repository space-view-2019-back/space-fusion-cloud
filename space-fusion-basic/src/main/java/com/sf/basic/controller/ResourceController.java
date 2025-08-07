package com.sf.basic.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.basic.model.dto.ResourceSortDTO;
import com.sf.basic.model.dto.menu.ResourceDTO;
import com.sf.basic.model.dto.menu.ResourceDirDTO;
import com.sf.basic.model.dto.menu.ResourceMenuDTO;
import com.sf.basic.model.entity.BSystem;
import com.sf.basic.model.entity.SResource;
import com.sf.basic.service.IBSystemService;
import com.sf.core.model.bo.sys.QuerySystemDTO;
import com.sf.basic.service.ISResourceService;
import com.sf.basic.utils.MenuUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreRedisGlobalConstant;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.permission.PermissionVo;
import com.sf.core.model.vo.resource.ResourceApiVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 资源管理
 */

@RestController
@RequestMapping("/resource")
@SatPermission(apiDesc = "资源管理", satellite = false)

public class ResourceController {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private ISResourceService resourceService;

    @Autowired
    private IBSystemService systemService;

    /**
     * 新增或更新目录。
     * <p>
     * 处理目录的新增或更新操作，如果未提供父级目录 ID，则默认设置为顶级菜单 ID。
     *
     * @param dirDTO 目录资源的数据传输对象，包含目录的详细信息。
     * @return CommonResponse<?> 返回操作结果，成功时返回通用响应对象。
     */
    @SatPermission(apiDesc = "目录管理", satellite = false)
    @PostMapping("/manageDir")
    public CommonResponse<?> manageDir(@Valid @RequestBody ResourceDirDTO dirDTO) {
        SResource resource = dirDTO.tranEty();
        resource.setParentId(ObjectUtil.isEmpty(dirDTO.getParentId()) ? MenuUtil.DEF_PARENT_ID : dirDTO.getParentId());
        resourceService.validResource(resource);
        resourceService.saveOrUpdate(resource);
        return CommonResponse.success(resource.getId());
    }


    /**
     * 新增或更新菜单。
     * <p>
     * 如果是更新操作，且权限代码发生变更，则会更新下级资源的权限代号。
     *
     * @param menuDTO 菜单资源的数据传输对象，包含菜单的详细信息。
     * @return CommonResponse<?> 返回操作的结果，成功时返回通用响应对象。
     */
    @PostMapping("/manageMenu")
    @SatPermission(apiDesc = "菜单管理", satellite = false)
    public CommonResponse<?> saveOrUpdateMenu(@Valid @RequestBody ResourceMenuDTO menuDTO) {
        SResource resource = menuDTO.tranEty();
        SResource parentRes = resourceService.getById(menuDTO.getParentId());
        if (ObjectUtil.isEmpty(parentRes)) {
            return CommonResponse.error("parentId");
        }
        menuDTO.setSystemId(parentRes.getSystemId());
        resourceService.validResource(resource);
        if (ObjectUtil.isNotNull(menuDTO.getId())) {
            SResource menuResource = resourceService.getById(menuDTO.getId());
            if (!menuResource.getPermissionCode().equals(menuDTO.getPermissionCode())) {
                // 下级资源代号替换
                resourceService.replacePermissionCode(menuDTO.getId(), menuResource.getPermissionCode() + StrUtil.COLON, menuDTO.getPermissionCode() + StrUtil.COLON);
            }
            if (!menuResource.getRelatedType().equals(menuDTO.getRelatedType())) {
                // 关联类型替换
                resourceService.lambdaUpdate().set(SResource::getRelatedType, menuResource.getRelatedType()).eq(SResource::getParentId, menuDTO.getId()).update();
            }
        } else {
            resource.setId(IdUtil.getSnowflakeNextId());
            resourceService.save(new SResource(resource.getId(), resource.getRelatedType(), resource.getSystemId()));
        }
        resourceService.saveOrUpdate(resource);

        return CommonResponse.success(resource.getId());
    }

    /**
     * 新增或更新资源。
     * <p>
     * 处理资源的新增或更新操作，并返回成功响应。
     *
     * @param resourceDTO 资源的数据传输对象，包含资源的详细信息。
     * @return CommonResponse<?> 返回操作结果，成功时返回通用响应对象。
     */
    @PostMapping("/manageResource")
    @SatPermission(apiDesc = "资源管理", satellite = false)
    public CommonResponse<?> manageResource(@Valid @RequestBody ResourceDTO resourceDTO) {
        List<Object> redisKeyList = resourceDTO.getApiList().stream()
                .map(s -> (Object) s)
                .collect(Collectors.toList());
        List<Object> redisValList = redisService.hGetBatch(SfCoreRedisGlobalConstant.HASH_SMC_SF_BASIC_USER_PERMISSION_API, redisKeyList);
        if (redisValList.size() != redisKeyList.size()) {
            return CommonResponse.error("错误的API资源");
        }
        SResource parentResource = resourceService.getById(resourceDTO.getParentId());
        if (ObjectUtil.isNull(parentResource)) {
            return CommonResponse.validateErrorMsg("parentId");
        }
        List<ResourceApiVo> apiList = new ArrayList<>();
        for (int idx = 0; idx < redisValList.size(); idx++) {
            apiList.add(new ResourceApiVo(resourceDTO.getApiList().get(idx), (Boolean) redisValList.get(idx)));
        }
        SResource resource = resourceDTO.tranEty();
        resource.setSystemId(parentResource.getSystemId());
        resource.setRelatedType(parentResource.getRelatedType());

        resourceService.validResource(resource);
        resourceService.saveOrUpdate(resource);

        return CommonResponse.success();
    }

    /**
     * 获取目录列表。
     * <p>
     * 返回所有目录资源的列表，用于前端选择使用。
     *
     * @return CommonResponse<List < SResource>> 成功时返回包含目录列表的通用响应对象。
     */
    @PostMapping("/getDirList")
    @SatPermission(apiDesc = "目录列表", satellite = false)
    public CommonResponse<List<SResource>> getDirList(@RequestBody @Valid QuerySystemDTO systemDTO) {
        return CommonResponse.success(resourceService.getDirList(systemDTO));
    }


    /**
     * 调整资源的排序。
     * <p>
     * 该方法根据给定的源资源和目标资源的ID，交换它们的排序值。
     * 在交换前，会检查两个资源是否属于同一层级，确保层级一致。
     *
     * @param sortDTO 包含源ID、目标ID和移动方向的资源排序数据传输对象。
     * @return CommonResponse<?> 操作结果的通用响应对象。
     */
    @PostMapping("/changeSort")
    @SatPermission(apiDesc = "排序调整", satellite = false)
    public CommonResponse<?> changeSort(@RequestBody @Valid ResourceSortDTO sortDTO) {
        Map<Long, SResource> resourceMap = resourceService.lambdaQuery().select(SResource::getId, SResource::getSort, SResource::getParentId)
                .in(SResource::getId, Arrays.asList(sortDTO.getSrcId(), sortDTO.getTarId())).list().stream().collect(Collectors.toMap(SResource::getId, Function.identity()));
        if (resourceMap.size() != 2) {
            return CommonResponse.validateError();
        }
        SResource srcRes = resourceMap.get(sortDTO.getSrcId()), tarRes = resourceMap.get(sortDTO.getTarId());
        if (!srcRes.getParentId().equals(tarRes.getParentId())) {
            return CommonResponse.error("层级异常");
        }
        Integer tempSort = tarRes.getSort();
        tarRes.setSort(srcRes.getSort());
        srcRes.setSort(tempSort);
        resourceService.updateMoveSort(srcRes.getParentId(), srcRes.getSort(), tarRes.getSort(), sortDTO.getMoveDown());
        resourceService.updateBatchById(Arrays.asList(srcRes, tarRes));
        return CommonResponse.success();
    }

    /**
     * 获取菜单列表。
     * <p>
     * 根据目录ID获取相关的菜单列表，并返回成功响应。
     *
     * @param dirId 目录ID，指定要获取菜单列表的目录。
     * @return CommonResponse<List < SResource>> 返回包含菜单列表的通用响应对象。
     */
    @GetMapping("/getMenuList")
    @SatPermission(apiDesc = "菜单列表", satellite = false)
    public CommonResponse<List<SResource>> getMenuList(@RequestParam Long dirId) {
        return CommonResponse.success(resourceService.getMenuList(dirId));
    }

    /**
     * 获取资源列表。
     * <p>
     * 根据菜单ID获取相关的资源列表，并返回成功响应。
     *
     * @param menuId 菜单ID，指定要获取资源列表的菜单。
     * @return CommonResponse<List < SResource>> 返回包含资源列表的通用响应对象。
     */
    @GetMapping("/getResList")
    @SatPermission(apiDesc = "资源列表", satellite = false)
    public CommonResponse<List<SResource>> getResList(@RequestParam Long menuId) {
        return CommonResponse.success(resourceService.getResList(menuId));
    }

    /**
     * 获取API列表。
     * <p>
     * 从缓存中获取系统资源的API列表，并返回给前端。
     *
     * @return CommonResponse<List < SystemResourceVo>> 成功时返回包含API列表的通用响应对象。
     */
    @SatPermission(apiDesc = "获取API列表", satellite = false)
    @GetMapping("/getApiList")
    public CommonResponse<List<PermissionVo>> getApiList(@RequestParam Long systemId) {
        BSystem system = systemService.getById(systemId);
        if(ObjectUtil.isNull(system)) {
            return CommonResponse.errorID();
        }
        String basicServiceName = "space-fusion-basic";
        List<PermissionVo> permissionVoList = new ArrayList<>();

        if(basicServiceName.equals(system.getSysCode())) {
            Object cacheObj =  redisService.hGet(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_PERMISSION_RESOURCE_MENU,basicServiceName);
            permissionVoList.add(new PermissionVo(basicServiceName, JacksonUtil.jsonToList(cacheObj.toString(), PermissionVo.class)));
        }else{
            List<Object> serviceList = new ArrayList<>();
            serviceList.add(basicServiceName);
            Map<Object, Object> serviceMap =  redisService.hGetAll(String.format(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_MODULE_SERVER, system.getSysCode()));
            serviceMap.forEach((key, value) -> {
                serviceList.add(String.valueOf(key));
            });
            List<Object> objectList = redisService.hGetBatch(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_PERMISSION_RESOURCE_MENU,serviceList);
            for (int idx = 0; idx < serviceList.size(); idx++) {
                String serviceName = (String) serviceList.get(idx);
                Object cacheObj = objectList.get(idx);
                if(ObjectUtil.isNotNull(cacheObj)) {
                    permissionVoList.add(new PermissionVo(serviceName, JacksonUtil.jsonToList(cacheObj.toString(), PermissionVo.class)));
                }
            }
        }
        return CommonResponse.success(permissionVoList);
    }

    /**
     * 移除指定资源。
     * <p>
     * 根据资源ID移除对应的资源，若资源不存在则返回错误信息。
     *
     * @param dataId 要移除的资源ID。
     * @return CommonResponse<?> 成功时返回操作成功的通用响应对象，失败时返回错误信息。
     */
    @PostMapping("/removeResource")
    @SatPermission(apiDesc = "资源移除", satellite = false)
    public CommonResponse<?> removeMenu(@RequestParam Long dataId) {
        SResource resource = resourceService.getById(dataId);
        if (ObjectUtil.isNull(resource)) {
            return CommonResponse.error("错误ID:" + dataId);
        }
        batchRemove(Arrays.asList(dataId));
        return CommonResponse.success();
    }

    /**
     * 批量移除资源及其子资源。
     * <p>
     * 根据给定的资源ID列表移除资源和关联的成员权限，同时异步移除子资源。
     *
     * @param dataIds 要移除的资源ID列表。
     */
    private void batchRemove(List<Long> dataIds) {
        resourceService.removeBatchByIds(dataIds);
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            List<SResource> subResourceList = resourceService.lambdaQuery().select(SResource::getId).in(SResource::getParentId, dataIds).list();
            if (CollectionUtil.isNotEmpty(subResourceList)) {
                batchRemove(subResourceList.stream().map(SResource::getId).collect(Collectors.toList()));
            }
        });
    }


}