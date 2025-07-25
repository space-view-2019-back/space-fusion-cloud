package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.auth.CancelAuthRangeDto;
import com.ht.cloud.model.dto.auth.MoveAuthRangeDto;
import com.ht.cloud.model.dto.auth.QueryAuthRangeDto;
import com.ht.cloud.model.dto.auth.SaveAuthRangeDto;
import com.ht.cloud.model.entity.RAuthRange;
import com.ht.cloud.model.vo.auth.AuthRangeVo;
import com.ht.cloud.service.IRAuthRangeService;
import com.ht.cloud.utils.SatStpUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 授权范围接口
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "授权范围接口")
@RequestMapping("authRange")
public class AuthRangeController {

    @Autowired
    private IRAuthRangeService authRangeService;


    /**
     * 查询可编辑授权列表。
     * <p>
     * 根据提供的授权范围查询参数和当前登录用户ID，返回符合条件的可编辑授权列表。
     * </p>
     *
     * @param authRangeDto 包含授权范围查询条件的DTO对象
     * @return 包含可编辑授权列表的响应对象
     */
    @PostMapping("/queryEditList")
    @SatPermission(apiDesc = "查询可编辑授权列表")
    public CommonResponse<List<VueSelectVO>> queryEditList(@RequestBody @Valid QueryAuthRangeDto authRangeDto) {
        return CommonResponse.success(authRangeService.queryEditList(authRangeDto, SatStpUtil.getLoginId()));
    }


    /**
     * 获取授权列表。
     * <p>
     * 返回符合条件的授权列表。
     * </p>
     *
     * @param authRangeDto 包含授权范围查询条件的DTO对象
     * @return 返回符合条件的授权列表
     */
    @PostMapping("/queryList")
    @SatPermission(apiDesc = "获取授权列表")
    public CommonResponse<List<AuthRangeVo>> queryList(@RequestBody @Valid QueryAuthRangeDto authRangeDto) {
        return CommonResponse.success(authRangeService.queryList(authRangeDto, SatStpUtil.getLoginId()));
    }

    /**
     * 保存授权信息。
     * <p>
     * 该方法用于保存或更新授权范围信息。如果传入的授权范围数据中包含关联的参数ID列表（`refIds`），
     * 则将其保存到数据库中。如果存在授权范围ID（`id`），则执行更新操作，否则执行插入操作。
     * - 如果 `refId` 和 `refIds` 都为空，则返回错误提示，要求必须包含关联信息。
     * - 如果 `refId` 不为空，则将其加入 `refIds` 中，清空其他的 `refIds` 列表。
     * - 根据是否传入授权范围ID决定是更新已有授权范围还是保存新的授权范围。
     *
     * @param saveAuthRangeDto 包含授权范围信息和关联参数ID的DTO
     * @return 返回操作结果，成功时返回空数据
     */
    @SatPermission(apiDesc = "保存授权信息")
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
     * 移除授权的某个参数。
     * <p>
     * 该方法用于根据传入的授权范围DTO，移除指定的授权范围参数ID。
     * - 首先根据传入的授权范围ID查询授权范围数据。
     * - 如果该授权范围数据不存在，返回验证失败提示。
     * - 如果该授权范围数据存在，将移除指定的参数ID，并更新授权范围数据。
     * - 如果所有参数都被移除，直接删除授权范围数据；如果仍有参数存在，更新授权范围的参数列表。
     *
     * @param authRangeDto 包含授权范围ID和需要移除的参数ID的DTO
     * @return 返回操作结果，成功时返回空数据
     */
    @SatPermission(apiDesc = "移除授权的某个参数")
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
     * 移除授权。
     * <p>
     * 根据传入的授权范围DTO对象，移除指定的授权记录。
     * </p>
     *
     * @param authRangeDto 包含要移除的授权范围信息的DTO对象
     * @return 返回操作成功的响应
     */
    @SatPermission(apiDesc = "移除授权")
    @PostMapping("/moveAuth")
    public CommonResponse<List<VueSelectVO>> moveAuth(@RequestBody @Valid MoveAuthRangeDto authRangeDto) {
        // 调用授权范围服务，根据ID移除授权范围记录
        authRangeService.removeById(authRangeDto.getId());

        // 返回操作成功的响应
        return CommonResponse.success();
    }


}
