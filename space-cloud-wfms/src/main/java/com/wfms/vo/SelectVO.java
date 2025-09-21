package com.wfms.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SelectVO {

    private String label;

    private String value;

    private List<SelectVO> children = new ArrayList<>();

    public SelectVO(String label, Object value) {
        this.label = label;
        this.value = value.toString();
    }

    public SelectVO(String data) {
        this.label = data;
        this.value = data;
        this.children = null;
    }

    public static SelectVO SignVo(String label, Object value) {
        SelectVO selectVO = new SelectVO(label, value);
        selectVO.setChildren(null);
        return selectVO;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SelectVO)) return false;
        SelectVO vo = (SelectVO) o;
        return Objects.equals(value, vo.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
}
