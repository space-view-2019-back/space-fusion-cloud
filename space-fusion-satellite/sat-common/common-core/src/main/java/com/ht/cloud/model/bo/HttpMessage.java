package com.ht.cloud.model.bo;


import com.ht.cloud.model.entity.BProviderServiceNotify;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HttpMessage {

    private BProviderServiceNotify service;

    private Object parms;

    private Object ret;

}
