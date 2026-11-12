package com.sf.biz.service.impl;

import com.sf.biz.dao.mapper.DCustomDictMapper;
import com.sf.biz.model.dto.dict.QueryCustomDictByLabelDTO;
import com.sf.biz.model.dto.dict.QueryCustomDictDTO;
import com.sf.biz.model.dto.dict.SaveCustomDictDTO;
import com.sf.biz.model.entity.DCustomDict;
import com.sf.biz.model.enums.CustomDictTypeEnum;
import com.sf.biz.model.vo.dict.CustomDictVO;
import com.sf.biz.service.IDCustomDictService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
@Slf4j
@Service
public class DCustomDictServiceImpl extends ServiceImpl<DCustomDictMapper, DCustomDict> implements IDCustomDictService {

    @Override
    public String getValue(String labelName) {
        DCustomDict dict = this.lambdaQuery().eq(DCustomDict::getLabel, labelName).one();
        return dict == null ? null : dict.getValue();
    }

    @Override
    public Map<String, CustomDictVO> listByLabelList(QueryCustomDictByLabelDTO dto) {
        if (dto == null || CollectionUtils.isEmpty(dto.getLabelList())) {
            return Collections.emptyMap();
        }
        List<DCustomDict> dictList = this.lambdaQuery()
                .in(DCustomDict::getLabel, dto.getLabelList())
                .list();
        if (CollectionUtils.isEmpty(dictList)) {
            return Collections.emptyMap();
        }
        return dictList.stream()
                .collect(Collectors.toMap(DCustomDict::getLabel, this::convertToVO, (v1, v2) -> v1, LinkedHashMap::new));
    }

    /**
     * 自定义字典实体转VO
     *
     * @param dict 字典实体
     * @return 字典VO
     */
    private CustomDictVO convertToVO(DCustomDict dict) {
        return CustomDictVO.builder()
                .id(dict.getId())
                .name(dict.getName())
                .label(dict.getLabel())
                .value(dict.getValue())
                .type(dict.getType())
                .build();
    }

    @Override
    public Page<CustomDictVO> listPage(QueryCustomDictDTO dto) {
        return baseMapper.listPage(dto);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveCustomDict(SaveCustomDictDTO dto) {
        // 对象类型的字典值必须是合法JSON
        if (CustomDictTypeEnum.JSON.equals(dto.getType())) {
            try {
                JacksonUtil.parseObject(dto.getValue(), Object.class);
            } catch (Exception e) {
                log.error("字典值JSON格式异常，字典名称:{}, 字典值:{}", dto.getName(), dto.getValue());
                throw new InvalidParamException("对象类型的字典值必须是合法JSON");
            }
        }
        // 字典标签全局唯一
        Long count = this.lambdaQuery()
                .eq(DCustomDict::getLabel, dto.getLabel())
                .ne(dto.getId() != null, DCustomDict::getId, dto.getId())
                .count();
        if (count != null && count > 0) {
            throw new InvalidParamException("字典标签已存在");
        }
        DCustomDict dict = new DCustomDict();
        dict.setId(dto.getId());
        dict.setName(dto.getName());
        dict.setLabel(dto.getLabel());
        dict.setValue(dto.getValue());
        dict.setType(dto.getType());
        if (dto.getId() == null) {
            save(dict);
        } else {
            if (getById(dto.getId()) == null) {
                throw new InvalidParamException("字典数据不存在");
            }
            dict.setLabel(null);
            updateById(dict);
        }
        return dict.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean removeCustomDict(Long id) {
        if (getById(id) == null) {
            throw new InvalidParamException("字典数据不存在");
        }
        return removeById(id);
    }
}
