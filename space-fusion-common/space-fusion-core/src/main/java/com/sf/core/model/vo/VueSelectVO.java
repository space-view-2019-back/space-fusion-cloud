package com.sf.core.model.vo;

import cn.hutool.core.collection.CollectionUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class VueSelectVO implements Serializable {

    private String label;

    private String value;

    private String key;

    private String key1;

    private List<VueSelectVO> children;

    @JsonIgnore
    private Map<String, VueSelectVO> uniqueLabelMap;

    public VueSelectVO(String label, Object value) {
        this.label = label;
        this.value = value.toString();
    }

    public VueSelectVO(String label, String value, String key) {
        this.label = label;
        this.value = value;
        this.key = key;
    }

    public VueSelectVO(String label, String value, String key, String key1) {
        this.label = label;
        this.value = value;
        this.key = key;
        this.key1 = key1;
    }

    public VueSelectVO(VueSelectVO selectVO) {
    }

    public static VueSelectVO makeDtl() {
        VueSelectVO vueSelectVO = new VueSelectVO();
        vueSelectVO.setChildren(new ArrayList<>());
        return vueSelectVO;
    }

    public static VueSelectVO makeDtl(String label, Object value) {
        VueSelectVO vueSelectVO = new VueSelectVO(label, value);
        vueSelectVO.setChildren(new ArrayList<>());
        return vueSelectVO;
    }

    public static VueSelectVO makeUniqueLabel(String label, Object value) {
        VueSelectVO vueSelectVO = makeDtl(label, value);
        vueSelectVO.setUniqueLabelMap(new HashMap<>());
        return vueSelectVO;
    }

    public static VueSelectVO makeVo(String label, Object value) {
        return new VueSelectVO(label, value);
    }

    public static VueSelectVO makeVo(String label, Object value, String key) {
        return new VueSelectVO(label, value.toString(), key);
    }

    public static VueSelectVO makeVo(String label, Object value, String key, String key1) {
        return new VueSelectVO(label, value.toString(), key, key1);
    }

    public VueSelectVO(String value) {
        this.label = value;
        this.value = value;
    }


    public void removeEmptyNode(List<VueSelectVO> children) {
        // 向上遍历比较麻烦，所以先用这个方法
        for (int idx = 0; idx < 10; idx++) {
            removeNode(children);
        }
    }

    private void removeNode(List<VueSelectVO> children) {
        if (CollectionUtil.isNotEmpty(children)) {
            children.removeIf(item -> null != item.getChildren() && item.children.isEmpty());
            children.forEach(item -> {
                removeNode(item.getChildren());
            });
        }
    }

    public void appendChildren(VueSelectVO vo) {
        children.add(vo);
    }

    public VueSelectVO appendUniqueChildren(VueSelectVO vo) {
        return uniqueLabelMap.computeIfAbsent(vo.getLabel(), k -> {
            appendChildren(vo);
            return vo;
        });
    }

}
