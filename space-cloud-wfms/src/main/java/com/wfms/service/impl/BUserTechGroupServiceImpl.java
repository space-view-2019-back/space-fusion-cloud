package com.wfms.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.wfms.dao.mapper.BUserTechGroupMapper;
import com.wfms.dto.userTechGroup.BatchDeleteDTO;
import com.wfms.dto.userTechGroup.BatchUpdateTechGroupDTO;
import com.wfms.dto.userTechGroup.QueryUserTechGroupDTO;
import com.wfms.dto.userTechGroup.SaveUserTechGroupDTO;
import com.wfms.dto.userTechGroup.UserTechGroupImportDTO;
import com.wfms.entity.BTechGroup;
import com.wfms.entity.BUserTechGroup;
import com.wfms.service.IBTechGroupService;
import com.wfms.service.IBUserTechGroupService;
import com.wfms.service.feign.SpaceFusionBasicFeignService;
import com.wfms.vo.userTechGroup.UserTechGroupVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 用户专业组配置表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-02-26
 */
@Service
public class BUserTechGroupServiceImpl extends ServiceImpl<BUserTechGroupMapper, BUserTechGroup> implements IBUserTechGroupService {

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBTechGroupService techGroupService;

    @Override
    public Page<UserTechGroupVo> getListPage(QueryUserTechGroupDTO query) {
        Page<BUserTechGroup> page = lambdaQuery()
                .eq(ObjectUtil.isNotNull(query.getUserId()), BUserTechGroup::getUserId, query.getUserId())
                .eq(ObjectUtil.isNotNull(query.getTechGroupId()), BUserTechGroup::getTechGroupId, query.getTechGroupId())
                .eq(BUserTechGroup::getDeleteFlag, false)
                .orderByDesc(BUserTechGroup::getCreateTime)
                .page(new Page<>(query.getCurrent(), query.getSize()));

        // 一次性获取本页涉及的专业组名称
        Set<Long> techGroupIds = page.getRecords().stream()
                .map(BUserTechGroup::getTechGroupId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> techGroupIdNameMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(techGroupIds)) {
            techGroupIdNameMap.putAll(techGroupService.lambdaQuery()
                    .select(BTechGroup::getId, BTechGroup::getTechGroup)
                    .in(BTechGroup::getId, techGroupIds)
                    .eq(BTechGroup::getDeleteFlag, Boolean.FALSE)
                    .list().stream().collect(Collectors.toMap(BTechGroup::getId, BTechGroup::getTechGroup)));
        }

        Page<UserTechGroupVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<UserTechGroupVo> voList = page.getRecords().stream().map(item -> {
            UserTechGroupVo vo = new UserTechGroupVo();
            BeanUtil.copyProperties(item, vo);
            if (Objects.nonNull(item.getTechGroupId())) {
                vo.setTechGroup(techGroupIdNameMap.get(item.getTechGroupId()));
            }
            return vo;
        }).collect(Collectors.toList());
        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public UserTechGroupVo saveOrUpdateUserTechGroup(SaveUserTechGroupDTO dto) {
        BTechGroup techGroup = techGroupService.getValidById(dto.getTechGroupId());
        if (ObjectUtil.isNull(techGroup)) {
            throw new InvalidParamException("专业组ID不存在");
        }

        // 校验唯一性：一个 user_id 在未删除数据中只能有一条记录
        long userCount = lambdaQuery()
                .eq(BUserTechGroup::getUserId, dto.getUserId())
                .eq(BUserTechGroup::getDeleteFlag, false)
                .ne(ObjectUtil.isNotNull(dto.getId()), BUserTechGroup::getId, dto.getId())
                .count();
        if (userCount > 0) {
            throw new InvalidParamException("该用户已存在专业组配置，不允许重复");
        }

        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        BUserTechGroup entity;

        if (ObjectUtil.isNotNull(dto.getId())) {
            entity = getById(dto.getId());
            if (ObjectUtil.isEmpty(entity)) {
                throw new InvalidParamException(dto.getId() + "ID错误");
            }
            entity.setUserId(dto.getUserId())
                    .setTechGroupId(dto.getTechGroupId())
                    .setUpdateUserId(curUserId)
                    .setUpdateTime(now);
        } else {
            entity = new BUserTechGroup();
            entity.setUserId(dto.getUserId())
                    .setTechGroupId(dto.getTechGroupId())
                    .setCreateUserId(curUserId)
                    .setCreateTime(now)
                    .setUpdateUserId(curUserId)
                    .setUpdateTime(now)
                    .setDeleteFlag(false);
        }

        boolean saveOrUpdate = saveOrUpdate(entity);
        if (!saveOrUpdate) {
            throw new InvalidParamException("保存失败");
        }

        UserTechGroupVo vo = new UserTechGroupVo();
        BeanUtil.copyProperties(entity, vo);
        vo.setTechGroup(techGroup.getTechGroup());
        return vo;
    }

    @Override
    public void batchUpdateTechGroup(BatchUpdateTechGroupDTO dto) {
        BTechGroup techGroup = techGroupService.getValidById(dto.getTechGroupId());
        if (ObjectUtil.isNull(techGroup)) {
            throw new InvalidParamException("专业组ID不存在");
        }
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        boolean update = lambdaUpdate()
                .in(BUserTechGroup::getId, dto.getIds())
                .eq(BUserTechGroup::getDeleteFlag, false)
                .set(BUserTechGroup::getTechGroupId, dto.getTechGroupId())
                .set(BUserTechGroup::getUpdateUserId, curUserId)
                .set(BUserTechGroup::getUpdateTime, now)
                .update();
        if (!update) {
            throw new InvalidParamException("修改失败");
        }
    }

    @Override
    public void removeUserTechGroup(Long id) {
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        boolean delete = lambdaUpdate()
                .eq(BUserTechGroup::getId, id)
                .set(BUserTechGroup::getDeleteFlag, true)
                .set(BUserTechGroup::getUpdateUserId, curUserId)
                .set(BUserTechGroup::getUpdateTime, now)
                .update();
        if (!delete) {
            throw new InvalidParamException("删除失败");
        }
    }

    @Override
    public void batchRemoveUserTechGroup(BatchDeleteDTO dto) {
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        boolean delete = lambdaUpdate()
                .in(BUserTechGroup::getId, dto.getIds())
                .set(BUserTechGroup::getDeleteFlag, true)
                .set(BUserTechGroup::getUpdateUserId, curUserId)
                .set(BUserTechGroup::getUpdateTime, now)
                .update();
        if (!delete) {
            throw new InvalidParamException("删除失败");
        }
    }

    @Override
    public String importUserTechGroup(MultipartFile file) {
        // 读取 Excel
        List<UserTechGroupImportDTO> dataList;
        try (InputStream inputStream = file.getInputStream();
             ExcelReader reader = ExcelUtil.getReader(inputStream)) {
            reader.addHeaderAlias("姓名", "nickname");
            reader.addHeaderAlias("专业组", "techGroup");
            dataList = reader.readAll(UserTechGroupImportDTO.class);
        } catch (IOException e) {
            throw new InvalidParamException("文件读取失败: " + e.getMessage());
        }

        if (CollectionUtil.isEmpty(dataList)) {
            throw new InvalidParamException("导入的 Excel 数据为空");
        }

        // 过滤姓名为空的行
        List<UserTechGroupImportDTO> validDataList = dataList.stream()
                .filter(dto -> StrUtil.isNotBlank(dto.getNickname()))
                .collect(Collectors.toList());

        if (CollectionUtil.isEmpty(validDataList)) {
            throw new InvalidParamException("Excel 中没有有效的姓名数据");
        }

        // 收集所有不重复的姓名
        List<String> nicknameList = validDataList.stream()
                .map(dto -> dto.getNickname().trim())
                .distinct()
                .collect(Collectors.toList());

        // 通过 Feign 查询所有用户，构建 姓名 -> userId 映射
        CommonResponse<Map<Long, UserBasicInfoVo>> response = spaceFusionBasicFeignService.userBasicMap();
        if (!response.isStatus() || response.getInfo() == null) {
            throw new InvalidParamException("查询用户信息失败");
        }
        Map<Long, UserBasicInfoVo> userBasicMap = response.getInfo();
        Map<String, Long> nicknameToUserIdMap = new HashMap<>();
        for (Map.Entry<Long, UserBasicInfoVo> entry : userBasicMap.entrySet()) {
            UserBasicInfoVo vo = entry.getValue();
            if (vo != null && StrUtil.isNotBlank(vo.getNickname())) {
                nicknameToUserIdMap.put(vo.getNickname(), entry.getKey());
            }
        }

        // 统一校验姓名是否存在，不存在则整体拒绝
        List<String> notExistUsers = nicknameList.stream()
                .filter(name -> !nicknameToUserIdMap.containsKey(name))
                .collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(notExistUsers)) {
            throw new InvalidParamException("以下用户不存在或已离职: " + String.join(", ", notExistUsers) + "，请检查数据后重新导入！");
        }

        // 一次性获取所有已有专业组，构建名称 -> ID 映射（不存在时在循环中按需新建）
        Map<String, Long> techGroupNameToIdMap = techGroupService.lambdaQuery()
                .select(BTechGroup::getId, BTechGroup::getTechGroup)
                .eq(BTechGroup::getDeleteFlag, Boolean.FALSE)
                .list().stream().collect(Collectors.toMap(BTechGroup::getTechGroup, BTechGroup::getId, (a, b) -> a));

        // 逐行处理
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        int createCount = 0;
        int updateCount = 0;
        int skipCount = 0;
        List<String> errorMessages = new ArrayList<>();

        for (int i = 0; i < validDataList.size(); i++) {
            int rowNum = i + 2;
            UserTechGroupImportDTO dto = validDataList.get(i);
            try {
                String nickname = dto.getNickname().trim();
                String techGroupName = StrUtil.isBlank(dto.getTechGroup()) ? "" : dto.getTechGroup().trim();

                if (StrUtil.isBlank(techGroupName)) {
                    errorMessages.add("第" + rowNum + "行：专业组不能为空");
                    continue;
                }

                // 专业组不存在则自动新建，并更新本地缓存 Map 供后续行复用
                Long techGroupId = techGroupNameToIdMap.computeIfAbsent(techGroupName, name -> {
                    BTechGroup created = techGroupService.getOrCreateByName(name);
                    return created.getId();
                });

                Long userId = nicknameToUserIdMap.get(nickname);

                // 查询该用户当前未删除的专业组记录（一个用户只有一条）
                BUserTechGroup existing = lambdaQuery()
                        .eq(BUserTechGroup::getUserId, userId)
                        .eq(BUserTechGroup::getDeleteFlag, false)
                        .one();

                if (existing != null) {
                    if (techGroupId.equals(existing.getTechGroupId())) {
                        // 专业组相同，忽略
                        skipCount++;
                    } else {
                        // 专业组不同，更新
                        existing.setTechGroupId(techGroupId)
                                .setUpdateUserId(curUserId)
                                .setUpdateTime(now);
                        updateById(existing);
                        updateCount++;
                    }
                } else {
                    // 不存在则新建
                    BUserTechGroup newRecord = new BUserTechGroup();
                    newRecord.setUserId(userId)
                            .setTechGroupId(techGroupId)
                            .setCreateUserId(curUserId)
                            .setCreateTime(now)
                            .setUpdateUserId(curUserId)
                            .setUpdateTime(now)
                            .setDeleteFlag(false);
                    save(newRecord);
                    createCount++;
                }
            } catch (Exception e) {
                errorMessages.add("第" + rowNum + "行：数据处理异常 - " + e.getMessage());
            }
        }

        if (CollectionUtil.isNotEmpty(errorMessages)) {
            throw new InvalidParamException("导入完成，新增 " + createCount + " 条，更新 " + updateCount
                    + " 条，忽略 " + skipCount + " 条，失败 " + errorMessages.size() + " 条：\n"
                    + String.join("\n", errorMessages));
        }

        return "导入成功，共新增 " + createCount + " 条，更新 " + updateCount + " 条，忽略 " + skipCount + " 条";
    }

    @Override
    public CommonResponse<String> getUserTechGroup(Long userId) {
        BUserTechGroup userTechGroup = this.lambdaQuery().eq(BUserTechGroup::getUserId, userId)
                .eq(BUserTechGroup::getDeleteFlag, false)
                .one();
        if (Objects.isNull(userTechGroup) || Objects.isNull(userTechGroup.getTechGroupId())) {
            return CommonResponse.error("未查询到专业组，请联系管理员去配置！");
        }
        BTechGroup techGroup = techGroupService.getValidById(userTechGroup.getTechGroupId());
        if (Objects.isNull(techGroup)) {
            return CommonResponse.error("专业组数据异常，请联系管理员处理！");
        }
        return CommonResponse.success(String.valueOf(techGroup.getId()));
    }
}
