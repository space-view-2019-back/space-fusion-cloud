package com.ht.cloud.model.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2021-09-27
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BProviderServiceNotify implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long providerId;

    private String callUrl;

    private String contentType;

    private String funCode;

    private String funDesc;

    private String requestMethod;

    private String header;


}
