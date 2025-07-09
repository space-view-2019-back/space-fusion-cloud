package com.sf.basic.model.bo.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SmUserLoginLimit implements Serializable {

    /**
     * 访问IP
     */
   private String hostIp;


    /**
     * 服务ID
     */
    private List<String> smIpList;

}
