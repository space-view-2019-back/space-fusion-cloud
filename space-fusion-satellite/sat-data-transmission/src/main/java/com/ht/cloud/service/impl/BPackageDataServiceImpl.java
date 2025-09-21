package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BPackageDataMapper;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.service.IBPackageDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-12-08
 */
@Service
public class BPackageDataServiceImpl extends ServiceImpl<BPackageDataMapper, BPackageData> implements IBPackageDataService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String INSERT_Package_DATA_SQL = "INSERT INTO b_package_data (id, data, type, valid, satellite_time, insert_time, package_id) " +
            "VALUES (?, ? , ?,  ?, ?, ?, ?)";
    private Integer BATCH_SIZE = 1000;

    @Override
    public void batchInsert(List<BPackageData> dataList) {
        CollectionUtil.split(dataList, BATCH_SIZE).forEach(insertData -> {
            jdbcTemplate.batchUpdate(INSERT_Package_DATA_SQL, new BatchPreparedStatementSetter() {
                @Override
                public void setValues(PreparedStatement ps, int i) throws SQLException {
                    BPackageData data = insertData.get(i);
                    ps.setLong(1, data.getId());
                    ps.setBytes(2, data.getData());
                    ps.setInt(3, data.getType());
                    ps.setBoolean(4, data.getValid());
                    ps.setTimestamp(5, data.getSatelliteTime());
                    ps.setTimestamp(6, data.getInsertTime());
                    ps.setLong(7, data.getPackageId());
                }

                @Override
                public int getBatchSize() {
                    return insertData.size();
                }
            });
        });
    }

}
