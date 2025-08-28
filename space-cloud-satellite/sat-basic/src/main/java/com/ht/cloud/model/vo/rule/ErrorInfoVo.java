package com.ht.cloud.model.vo.rule;

import com.ht.cloud.model.entity.BError;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErrorInfoVo {

    /**
     * 空为添加
     */
    private Long id;

    /**
     * 故障编号
     */
    private String code;

    /**
     * 故障名称
     */
    private String name;

    /**
     * 责任分系统（数据间逗号隔开）
     */
    private String mainSystem;

    /**
     * 相关分系统（数据间逗号隔开）
     */
    private String relatedSystem;


    /**
     * 预设故障等级，与文档对应（1-灾难性故障 2-关键性故障 3-非主要故障 4-轻度故障）
     */
    private Integer presetLevel;

    /**
     * 运管系统故障等级
     */
    private Integer level;

    /**
     * 处理优先级
     */
    private Integer priority;

    public BError transError() {
        return new BError(id, code, name, mainSystem, relatedSystem, presetLevel, level, priority);
    }
}
