package com.example.provider.config;

import com.baomidou.dynamic.datasource.DynamicRoutingDataSource;
import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 多数据源测试自动初始化组件
 *
 * 实现 InitializingBean，在 Spring 容器初始化完成后自动执行一次
 */
@Component
public class MultiDataSourceTestInitializer implements InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(MultiDataSourceTestInitializer.class);

    private final DataSource dataSource;
    private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
    private boolean initialized = false;

    public MultiDataSourceTestInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void afterPropertiesSet() {
        initAll();
    }

    /**
     * 初始化所有数据源（表结构 + 数据）
     * 只会执行一次，后续调用无效
     */
    public void initAll() {
        if (initialized) {
            log.debug("多数据源已初始化，跳过");
            return;
        }

        if (dataSource instanceof DynamicRoutingDataSource) {
            DynamicRoutingDataSource dynamicDataSource = (DynamicRoutingDataSource) dataSource;
            dynamicDataSource.getDataSources().forEach((dsName, ds) -> initDataSource(dsName, ds));
            initialized = true;
            log.info("多数据源自动初始化完成");
        }
    }

    /**
     * 重置初始化状态（测试中如需重新初始化可调用此方法）
     */
    public void reset() {
        initialized = false;
    }

    /**
     * 重新初始化所有数据源
     */
    public void reinitialize() {
        reset();
        initAll();
    }

    /**
     * 在指定数据源上执行单个 SQL 脚本
     *
     * @param dsName      数据源名称（如 "master", "slave"）
     * @param scriptPath  SQL 脚本路径（如 "classpath:sql/master/schema.sql"）
     */
    public void executeSqlScript(String dsName, String scriptPath) {
        log.info("在数据源 [{}] 上执行脚本: {}", dsName, scriptPath);
        
        if (dataSource instanceof DynamicRoutingDataSource) {
            DynamicRoutingDataSource dynamicDataSource = (DynamicRoutingDataSource) dataSource;
            DataSource ds = dynamicDataSource.getDataSource(dsName);
            
            if (ds == null) {
                throw new RuntimeException("未找到数据源: " + dsName);
            }

            DynamicDataSourceContextHolder.push(dsName);
            try {
                try (Connection conn = ds.getConnection()) {
                    ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
                    populator.setContinueOnError(true);
                    populator.setIgnoreFailedDrops(true);

                    var resources = resolver.getResources(scriptPath);
                    if (resources.length == 0) {
                        throw new RuntimeException("未找到脚本文件: " + scriptPath);
                    }

                    populator.addScripts(resources);
                    populator.populate(conn);
                    log.info("脚本执行完成: {}", scriptPath);
                }
            } catch (Exception e) {
                throw new RuntimeException("执行脚本失败: " + scriptPath, e);
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        }
    }

    /**
     * 在指定数据源上执行多个 SQL 脚本
     *
     * @param dsName       数据源名称
     * @param scriptPaths  SQL 脚本路径数组
     */
    public void executeSqlScripts(String dsName, String... scriptPaths) {
        for (String scriptPath : scriptPaths) {
            executeSqlScript(dsName, scriptPath);
        }
    }

    /**
     * 在所有数据源上执行指定脚本
     *
     * @param scriptPath  SQL 脚本路径（会自动替换 {dsName} 占位符）
     */
    public void executeSqlScriptOnAllDataSources(String scriptPath) {
        if (dataSource instanceof DynamicRoutingDataSource) {
            DynamicRoutingDataSource dynamicDataSource = (DynamicRoutingDataSource) dataSource;
            dynamicDataSource.getDataSources().keySet().forEach(dsName -> {
                String resolvedPath = scriptPath.replace("{dsName}", dsName);
                executeSqlScript(dsName, resolvedPath);
            });
        }
    }

    /**
     * 执行任意 SQL 语句
     *
     * @param dsName  数据源名称
     * @param sql     SQL 语句
     */
    public void executeSql(String dsName, String sql) {
        log.info("在数据源 [{}] 上执行 SQL: {}", dsName, sql);

        if (dataSource instanceof DynamicRoutingDataSource) {
            DynamicRoutingDataSource dynamicDataSource = (DynamicRoutingDataSource) dataSource;
            DataSource ds = dynamicDataSource.getDataSource(dsName);

            if (ds == null) {
                throw new RuntimeException("未找到数据源: " + dsName);
            }

            DynamicDataSourceContextHolder.push(dsName);
            try {
                try (Connection conn = ds.getConnection()) {
                    try (var stmt = conn.createStatement()) {
                        stmt.execute(sql);
                    }
                    log.info("SQL 执行完成");
                }
            } catch (SQLException e) {
                throw new RuntimeException("执行 SQL 失败: " + sql, e);
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        }
    }

    private void initDataSource(String dsName, DataSource ds) {
        log.info("初始化数据源: {}", dsName);
        try (Connection conn = ds.getConnection()) {
            String baseLocation = "classpath:sql/" + dsName + "/";

            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.setContinueOnError(true);
            populator.setIgnoreFailedDrops(true);

            try {
                var schemaResources = resolver.getResources(baseLocation + "schema.sql");
                if (schemaResources.length > 0) {
                    populator.addScripts(schemaResources);
                }
            } catch (Exception e) {
                log.debug("未找到 schema 脚本: {}", baseLocation + "schema.sql");
            }

            try {
                var dataResources = resolver.getResources(baseLocation + "data.sql");
                if (dataResources.length > 0) {
                    populator.addScripts(dataResources);
                }
            } catch (Exception e) {
                log.debug("未找到 data 脚本: {}", baseLocation + "data.sql");
            }

            populator.populate(conn);
            log.info("数据源 {} 初始化完成", dsName);
        } catch (SQLException e) {
            throw new RuntimeException("初始化数据源 " + dsName + " 失败", e);
        }
    }
}