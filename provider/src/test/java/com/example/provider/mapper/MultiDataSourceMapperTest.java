package com.example.provider.mapper;

import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import com.example.provider.config.MultiDataSourceTestInitializer;
import com.example.provider.entity.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 多数据源测试示例
 *
 * 关键说明：
 * 1. MultiDataSourceTestInitializer 实现 InitializingBean，容器启动时自动初始化
 * 2. SQL 脚本位于 classpath:sql/{dsName}/schema.sql 和 data.sql
 * 3. 使用 DynamicDataSourceContextHolder 手动切换数据源
 * 4. 每个测试方法前通过 @BeforeEach + reinitialize() 确保数据隔离
 */
@SpringBootTest
@ActiveProfiles("test")
class MultiDataSourceMapperTest {

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private MultiDataSourceTestInitializer dataInitializer;

    @BeforeEach
    void setUp() {
        dataInitializer.reinitialize();
    }

    @Test
    @DisplayName("多数据源数据隔离测试")
    void testMultiDataSourceIsolation() {
        DynamicDataSourceContextHolder.push("master");
        List<Product> masterProducts;
        try {
            masterProducts = productMapper.selectList(null);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }

        assertThat(masterProducts).hasSize(4);
        assertThat(masterProducts.get(0).getDescription()).isEqualTo("苹果旗舰手机");

        DynamicDataSourceContextHolder.push("slave");
        List<Product> slaveProducts;
        try {
            slaveProducts = productMapper.selectList(null);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }

        assertThat(slaveProducts).hasSize(2);
        assertThat(slaveProducts.get(0).getDescription()).isEqualTo("苹果旗舰手机（从库）");
    }

    @Test
    @DisplayName("主库插入测试")
    void testMasterInsert() {
        DynamicDataSourceContextHolder.push("master");
        try {
            Product product = Product.builder()
                .name("Test Product")
                .price(BigDecimal.valueOf(999))
                .stock(10)
                .description("测试商品")
                .category("测试")
                .status(1)
                .build();
            productMapper.insert(product);
            assertThat(product.getId()).isNotNull();

            List<Product> products = productMapper.selectList(null);
            assertThat(products).hasSize(5);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    @Test
    @DisplayName("从库插入测试")
    void testSlaveInsert() {
        DynamicDataSourceContextHolder.push("slave");
        try {
            Product product = Product.builder()
                .name("Slave Product")
                .price(BigDecimal.valueOf(888))
                .stock(20)
                .description("从库测试商品")
                .category("测试")
                .status(1)
                .build();
            productMapper.insert(product);
            assertThat(product.getId()).isNotNull();

            List<Product> products = productMapper.selectList(null);
            assertThat(products).hasSize(3);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    @Test
    @DisplayName("主从库数据互不影响")
    void testMasterSlaveIndependent() {
        DynamicDataSourceContextHolder.push("master");
        try {
            Product product = Product.builder()
                .name("Master Only")
                .price(BigDecimal.valueOf(100))
                .stock(1)
                .description("仅存在于主库")
                .category("测试")
                .status(1)
                .build();
            productMapper.insert(product);

            List<Product> masterProducts = productMapper.selectList(null);
            assertThat(masterProducts).hasSize(5);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }

        DynamicDataSourceContextHolder.push("slave");
        try {
            List<Product> slaveProducts = productMapper.selectList(null);
            assertThat(slaveProducts).hasSize(2);
            assertThat(slaveProducts).noneMatch(p -> "Master Only".equals(p.getName()));
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }
}