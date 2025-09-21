package com.ht.cloud.model.dto;

import com.ht.cloud.model.entity.BModel;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

@Data
@NoArgsConstructor
public class QueryModelPage extends Page<BModel>{
    /**
     * 型号名称
     */
    private String name;

    /**
     * 型号代号
     */
    private String code;

    /**
     * 型号类别
     */
    private String type;

    /**
     * 用户
     */
    private String useAccount;

    /**
     * 项目经理
     */
    private Long projectUserId;

}
