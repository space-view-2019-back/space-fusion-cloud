package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.auth.*;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.RAuthRange;
import com.ht.cloud.model.vo.auth.AuthRangeVo;
import com.ht.cloud.service.IBParamService;
import com.ht.cloud.service.IRAuthRangeService;
import com.ht.cloud.utils.SatStpUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.JacksonUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 授权范围接口
 */
@Slf4j
@Tag(name = "authRangeController", description = "授权范围接口相关的功能，包括授权范围的查询、保存、移除等功能")
@RestController
@SatPermission(apiDesc = "授权范围接口",satellite = true)
@RequestMapping("authRange")
public class AuthRangeController {

    @Autowired
    private IRAuthRangeService authRangeService;

    @Autowired
    private IBParamService paramService;

    /**
     * 查询可编辑授权列表
     */
    @Operation(summary = "查询可编辑授权列表", description = "查询当前用户可编辑的授权范围列表")
    @PostMapping("/queryEditList")
    @SatPermission(satellite = true, apiDesc = "查询可编辑授权列表")
    public CommonResponse<List<VueSelectVO>> queryEditList(@RequestBody @Valid QueryAuthRangeDto authRangeDto) {
        return CommonResponse.success(authRangeService.queryEditList(authRangeDto, SatStpUtil.getLoginId()));
    }


    /**
     * 获取授权列表
     */
    @Operation(summary = "获取授权列表", description = "根据查询条件获取授权范围列表")
    @PostMapping("/queryList")
    @SatPermission(satellite = true, apiDesc = "获取授权列表")
    public CommonResponse<List<AuthRangeVo>> queryList(@RequestBody @Valid QueryAuthRangeDto authRangeDto) {
        return CommonResponse.success(authRangeService.queryList(authRangeDto, SatStpUtil.getLoginId()));
    }

    /**
     * 保存授权信息
     */
    @Operation(summary = "保存授权信息", description = "新增或更新授权范围信息，需至少包含一个关联参数ID")
    @SatPermission(satellite = true, apiDesc = "保存授权信息")
    @PostMapping("/save")
    public CommonResponse<List<VueSelectVO>> save(@RequestBody @Valid SaveAuthRangeDto saveAuthRangeDto) {
        // 校验传入的授权范围数据，确保至少有一个关联参数ID
        if (ObjectUtil.isNull(saveAuthRangeDto.getRefId()) && CollectionUtil.isEmpty(saveAuthRangeDto.getRefIds())) {
            return CommonResponse.error("必须含有关联信息");  // 如果没有关联参数信息，返回错误提示
        }

        // 如果传入了单个授权参数ID，将其添加到 refIds 列表中，并清空其他的 refIds
        if (ObjectUtil.isNotNull(saveAuthRangeDto.getRefId())) {
            saveAuthRangeDto.getRefIds().clear();
            saveAuthRangeDto.getRefIds().add(saveAuthRangeDto.getRefId());
        }

        // 将 DTO 转换为授权范围实体对象，并设置当前操作用户的ID
        RAuthRange authRange = saveAuthRangeDto.transEty(SatStpUtil.getLoginId());

        // 如果存在授权范围ID（即执行更新操作）
        if (ObjectUtil.isNotNull(authRange.getId())) {
            // 查询现有的授权范围数据
            RAuthRange cacheData = authRangeService.getById(authRange.getId());

            // 如果查询不到该授权范围数据，返回验证失败
            if (ObjectUtil.isNull(cacheData)) {
                return CommonResponse.validateError("ID");  // 授权范围ID无效，返回验证失败
            }
            // 更新授权范围的引用ID列表
            authRange.setRefIds(cacheData.transRefId(saveAuthRangeDto.getRefIds()));
//            if(saveAuthRangeDto.getRefIds().size() > 200){
//                return CommonResponse.error("最大支持200..当前： "+authRange.getRefIds().length());  // 授权范围ID无效，返回验证失败
//            }
            // 执行更新操作
            authRangeService.updateById(authRange);
        } else {
            // 如果没有授权范围ID（即执行插入操作），将引用ID列表转换并保存
            authRange.setRefIds(authRange.transRefId(saveAuthRangeDto.getRefIds()));
            // 保存新的授权范围数据
            authRangeService.save(authRange);
        }
        // 返回操作成功的响应
        return CommonResponse.success();
    }


    /**
     * 移除授权的某个参数
     */
    @Operation(summary = "移除授权的某个参数", description = "从授权范围中移除指定的关联参数，若参数为空则删除该授权")
    @SatPermission(satellite = true, apiDesc = "移除授权的某个参数")
    @PostMapping("/moveRef")
    public CommonResponse<List<VueSelectVO>> moveRef(@RequestBody @Valid CancelAuthRangeDto authRangeDto) {
        // 根据传入的授权范围ID查询授权范围数据
        RAuthRange cacheData = authRangeService.getById(authRangeDto.getId());

        // 如果授权范围数据不存在，返回验证失败
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }
        // 获取授权范围中的引用ID列表
        List<Long> idList = RAuthRange.transListId(cacheData.getRefIds());
        // 移除指定的参数ID
        idList.remove(authRangeDto.getRefId());

        // 如果参数列表为空，删除授权范围数据
        if (CollectionUtil.isEmpty(idList)) {
            authRangeService.removeById(cacheData);
        } else {
            // 如果仍有参数存在，更新授权范围数据
            cacheData.setRefIds(JacksonUtil.toJsonString(idList));
            authRangeService.updateById(cacheData);
        }

        // 返回操作成功的响应
        return CommonResponse.success();
    }


    /**
     * 移除授权
     */
    @Operation(summary = "移除授权", description = "根据授权范围ID删除授权范围记录")
    @SatPermission(satellite = true, apiDesc = "移除授权")
    @PostMapping("/moveAuth")
    public CommonResponse<List<VueSelectVO>> moveAuth(@RequestBody @Valid MoveAuthRangeDto authRangeDto) {
        // 调用授权范围服务，根据ID移除授权范围记录
        authRangeService.removeById(authRangeDto.getId());

        // 返回操作成功的响应
        return CommonResponse.success();
    }

    /**
     * 授权参数顺序调整
     */
    @Operation(summary = "授权参数顺序调整", description = "根据传入的ID顺序更新授权范围中关联参数的排序")
    @SatPermission(satellite = true, apiDesc = "授权参数顺序调整")
    @PostMapping("/sortChange")
    public CommonResponse<List<VueSelectVO>> sortChange(@RequestBody @Valid AuthSortChangeDto authRangeDto) {
        // 根据传入的授权范围ID查询授权范围数据
        RAuthRange cacheData = authRangeService.getById(authRangeDto.getId());
        // 如果授权范围数据不存在，返回验证失败
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }
        cacheData.setRefIds(JacksonUtil.toJsonString(authRangeDto.getRefIds()));
        authRangeService.updateById(cacheData);
        // 返回操作成功的响应
        return CommonResponse.success();
    }

    /**
     * 复制授权信息
     */
    @Operation(summary = "复制授权信息", description = "将指定授权范围复制到其他卫星，依据参数编码映射关联参数")
    @SatPermission(satellite = true, apiDesc = "复制授权信息")
    @PostMapping("/copy")
    public CommonResponse<?> copy(@RequestBody @Valid AuthRangeCopyDto authRangeCopyDto) {
        RAuthRange authRange = authRangeService.getById(authRangeCopyDto.getId());
        if (ObjectUtil.isNull(authRange)) {
            return CommonResponse.errorID();
        }
        authRangeCopyDto.getTarSatelliteIds().remove(authRange.getSatelliteId());
        // 获取授权范围中的引用ID列表
        List<Long> idList = RAuthRange.transListId(authRange.getRefIds());
        if(CollectionUtil.isEmpty(idList)) {
            return CommonResponse.error("无可复制参数");
        }
        List<BParam> paramList =  idList.stream().map(item-> ServiceUtil.instance.getParamMap().get(item)).toList();
        Map<String,Long> paramCodeMap =   paramList.stream().collect(Collectors.toMap(BParam::getParaCode,BParam::getId,(e1,e2)->e1));
        authRangeCopyDto.getTarSatelliteIds().forEach(satelliteId->{
            log.info("复制至{}",satelliteId);
            Map<String,Long> cacheParamCodeMap =   paramService.lambdaQuery()
                    .eq(BParam::getSatelliteId,satelliteId)
                    .in(BParam::getParaCode,paramCodeMap.keySet()).list().stream().collect(Collectors.toMap(BParam::getParaCode,BParam::getId));
            List<Long> newIdList = new ArrayList<>();
            paramList.forEach((paramItem)->{
                newIdList.add(cacheParamCodeMap.get(paramItem.getParaCode()));
            });
            authRange.setAuthName(authRangeCopyDto.getAuthName());
            authRange.setId(IdUtil.getSnowflakeNextId());
            authRange.setSatelliteId(satelliteId);
            authRange.setRefIds(JacksonUtil.toJsonString(newIdList));
            authRangeService.save(authRange);
        });
        // 返回操作成功的响应
        return CommonResponse.success();
    }

}
