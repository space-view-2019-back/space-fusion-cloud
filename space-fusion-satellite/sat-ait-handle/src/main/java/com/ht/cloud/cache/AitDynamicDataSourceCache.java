package com.ht.cloud.cache;

import cn.hutool.core.util.StrUtil;
import com.baomidou.dynamic.datasource.DynamicRoutingDataSource;
import com.baomidou.dynamic.datasource.creator.DataSourceProperty;
import com.baomidou.dynamic.datasource.creator.DefaultDataSourceCreator;
import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import com.ht.cloud.constant.AitCustomGlobalConstant;
import com.ht.cloud.model.entity.BSysClass;
import com.ht.cloud.model.entity.GStyle;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Slf4j
@Data
@NoArgsConstructor
public class AitDynamicDataSourceCache  {

    private DefaultDataSourceCreator dataSourceCreator;

    private DynamicRoutingDataSource dynamicRoutingDataSource;

    public AitDynamicDataSourceCache(DefaultDataSourceCreator dataSourceCreator, DynamicRoutingDataSource dynamicRoutingDataSource) {
        this.dataSourceCreator = dataSourceCreator;
        this.dynamicRoutingDataSource = dynamicRoutingDataSource;
    }

    private static final String DEFAULT_DRIVER = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
    private static final String SQLSERVER_URL_PATTERN = "jdbc:sqlserver://%s:%s;databaseName=%s;encrypt=true;trustServerCertificate=true";

    private final Map<String, String> styleCodeToDataSourceKey = new ConcurrentHashMap<>();
    private final Map<String, GStyle> styleSnapshot = new ConcurrentHashMap<>();


    @PostConstruct
    public void init() {
        log.info("AitDynamicDataSourceCache 已就绪");
    }

    public String register(GStyle style) {
        String styleCode = StrUtil.blankToDefault(style.getStyleCode(), style.getStyleName());
        String dataSourceKey = buildDataSourceKey(styleCode);
        DataSourceProperty property = buildProperty(style, dataSourceKey);
        DataSource dataSource = dataSourceCreator.createDataSource(property);
        dynamicRoutingDataSource.addDataSource(dataSourceKey, dataSource);
        styleCodeToDataSourceKey.put(styleCode, dataSourceKey);
        styleSnapshot.put(styleCode, style);
        log.info("已注册样式 [{}] 的动态数据源：{}", styleCode, dataSourceKey);
        return dataSourceKey;
    }

    public <T> T execute(String styleCode, Supplier<T> supplier) {
        String dataSourceKey = styleCodeToDataSourceKey.get(styleCode);
        if (StrUtil.isBlank(dataSourceKey)) {
            throw new IllegalArgumentException("未找到样式对应的数据源：" + styleCode);
        }
        return executeDB(dataSourceKey,supplier);
    }

    public <T> T executeDB(String dataSourceKey, Supplier<T> supplier) {
        DynamicDataSourceContextHolder.push(dataSourceKey);
        try {
//            log.info("数据域切换 {} ",dataSourceKey);
            return supplier.get();
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    private DataSourceProperty buildProperty(GStyle style, String dataSourceKey) {
        DataSourceProperty property = new DataSourceProperty();
        property.setPoolName(dataSourceKey);
        property.setDriverClassName(DEFAULT_DRIVER);
        property.setUrl(buildJdbcUrl(style));
        property.setUsername(style.getStyleDbUser());
        property.setPassword(style.getSytleDbPass());
        return property;
    }

    private String buildJdbcUrl(GStyle style) {
        return String.format(SQLSERVER_URL_PATTERN, style.getStyleDbIp(), style.getStyleDbPort(), style.getStyleDbName());
    }

    private String buildDataSourceKey(String styleCode) {
//        return StrUtil.join("-", AitCustomGlobalConstant.REQ_DB, styleCode);
        return styleCode;
    }



}