package com.tw.auction;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.persistence.EntityManager;
import javax.sql.DataSource;
import javax.transaction.Transactional;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TruncateDatabaseService {

    @Autowired
    protected DataSource dataSource;

    @Autowired
    private EntityManager entityManager;

    private List<String> tableNames = new ArrayList<>();

    @Transactional
    public void truncateTable() throws Exception {
        if (CollectionUtils.isEmpty(tableNames)) {
            tableNames = getTableNamesForTruncate();
        }
        tableNames.forEach(
                tableName -> {
                    entityManager.createNativeQuery("TRUNCATE TABLE " + tableName).executeUpdate();
                }
        );
    }

    private List<String> getTableNamesForTruncate() throws Exception {
        List<String> tableNamesForTruncate = new ArrayList<>();

        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            ResultSet tableList = metaData.getTables(null, null, null, new String[]{"TABLE"});
            while (tableList.next()) {
                String tableName = tableList.getString("TABLE_NAME");
                tableNamesForTruncate.add(tableName);
            }
        }
        return tableNamesForTruncate.stream()
                .filter(tableName -> !tableName.endsWith("_view")).collect(Collectors.toList());
    }
}
