package com.wfms.vo.user;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserSelectVO {

    private String label;

    private String value;

    private String techGroup;

    private List<UserSelectVO> children = new ArrayList<>();

    public UserSelectVO(String label, Object value) {
        this.label = label;
        this.value = value.toString();
    }

    public UserSelectVO(String data) {
        this.label = data;
        this.techGroup = null;
        this.value = data;
        this.children = null;
    }

    public static UserSelectVO userVo(String label, Object value, String techGroup) {
        UserSelectVO selectVO = new UserSelectVO(label, value);
        selectVO.setChildren(null);
        selectVO.setTechGroup(techGroup);
        return selectVO;
    }

}
