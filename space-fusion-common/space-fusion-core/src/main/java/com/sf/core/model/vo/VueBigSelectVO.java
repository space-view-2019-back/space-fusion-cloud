package com.sf.core.model.vo;

import com.sf.core.model.enums.ActiveStatusEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class VueBigSelectVO {

    /**
     * 标签
     */
    private String l;

    /**
     * 值
     */
    private String v;

    /**
     * 删除时传的key
     */
    private String k;

    /**
     * 子节点
     */
    private List<VueBigSelectVO> c;

    /**
     * 激活状态
     */
    private ActiveStatusEnum atv = ActiveStatusEnum.INACTIVE;

    public VueBigSelectVO(String l, Object v) {
        this.l = l;
        this.v = v.toString();
    }

    public VueBigSelectVO(String l, String v, String k) {
        this.l = l;
        this.v = v;
        this.k = k;
    }

    public void putKey(Object k) {
        this.k = k.toString();
    }

    public static VueBigSelectVO makeDtl(String label, Object value) {
        VueBigSelectVO vueSelectVO = makeVo(label, value);
        vueSelectVO.setC(new ArrayList<>());
        return vueSelectVO;
    }

    public static VueBigSelectVO makeDtl(String label, Object value, Object k) {
        VueBigSelectVO vueSelectVO = makeVo(label, value,k);
        vueSelectVO.setC(new ArrayList<>());
        return vueSelectVO;
    }

    public static VueBigSelectVO makeVo(String label, Object value, Object k) {
        return new VueBigSelectVO(label, value.toString(), k.toString());
    }

    public static VueBigSelectVO makeVo(String label, Object value) {
        return new VueBigSelectVO(label, value);
    }

}
