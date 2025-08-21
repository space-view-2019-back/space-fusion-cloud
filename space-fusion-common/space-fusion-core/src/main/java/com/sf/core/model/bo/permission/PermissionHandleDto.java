package com.sf.core.model.bo.permission;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;

import com.sf.core.model.enums.ActiveStatusEnum;
import com.sf.core.model.vo.VueBigSelectVO;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class PermissionHandleDto {

    private Long systemId;

    private Map<String, VueBigSelectVO> bigSelectVOMap = new HashMap<>();

    private List<VueBigSelectVO> vueBigSelectVOList = new ArrayList<>();

    public PermissionHandleDto(Long systemId) {
        this.systemId = systemId;
    }

    public void addVo(VueBigSelectVO selectVO) {
        if (!bigSelectVOMap.containsKey(selectVO.getV())) {
            vueBigSelectVOList.add(selectVO);
            bigSelectVOMap.put(selectVO.getV(), selectVO);
        }
    }

    // public VueBigSelectVO getVo(BPackage bPackage) {
    //     String dataId = bPackage.getId().toString();
    //     if (!bigSelectVOMap.containsKey(dataId)) {
    //         return VueBigSelectVO.makeRoot(bPackage);
    //     }
    //     return bigSelectVOMap.get(dataId);
    // }
    //
    // public VueBigSelectVO getVo(BInstructionGroup instructionGroup) {
    //     String dataId = instructionGroup.getId().toString();
    //     if (!bigSelectVOMap.containsKey(dataId)) {
    //         return VueBigSelectVO.makeRoot(instructionGroup);
    //     }
    //     return bigSelectVOMap.get(dataId);
    // }

    public void transMap() {
        appendToMap(vueBigSelectVOList);
    }

    public void setSelectActive(PermissionHandleDto tarHandleVo) {
        this.transMap();
        tarHandleVo.transMap();
        tarHandleVo.getBigSelectVOMap().forEach((key, value) -> {
            VueBigSelectVO selectVO = getBigSelectVOMap().get(key);
            if (ObjectUtil.isNotNull(selectVO)) {
                selectVO.setAtv(ActiveStatusEnum.ACTIVE);
                selectVO.setK(value.getK());
            }
        });

        // 第二步：检查父节点激活状态，只有所有子节点都激活时父节点才激活
        updateParentActiveStatus(vueBigSelectVOList);
    }

    /**
     * 更新父节点的激活状态
     * 规则：只有当所有子节点都激活时，父节点才保持激活状态，否则设为未激活
     *
     * @param nodeList 节点列表
     */
    private void updateParentActiveStatus(List<VueBigSelectVO> nodeList) {
        if (CollectionUtil.isEmpty(nodeList)) {
            return;
        }

        nodeList.forEach(node -> {
            // 递归处理子节点
            if (CollectionUtil.isNotEmpty(node.getC())) {
                updateParentActiveStatus(node.getC());

                // 检查当前节点是否应该保持激活状态
                boolean allChildrenActive = node.getC().stream()
                        .allMatch(child -> ActiveStatusEnum.ACTIVE.equals(child.getAtv()));

                // 如果有子节点但不是所有子节点都激活，则当前节点设为未激活
                if (!allChildrenActive) {
                    node.setAtv(ActiveStatusEnum.INACTIVE);
                    node.setK(null); // 清空key，因为未激活状态不需要key
                }
            }
        });
    }

    public void appendToMap(List<VueBigSelectVO> handleList) {
        if (CollectionUtil.isNotEmpty(handleList)) {
            handleList.forEach(selectVO -> {
                bigSelectVOMap.put(selectVO.getV(), selectVO);
                appendToMap(selectVO.getC());
            });
        }
    }

    public void addAllVo(List<VueBigSelectVO> handleList) {
        vueBigSelectVOList.addAll(handleList);
        appendToMap(vueBigSelectVOList);
    }

}
