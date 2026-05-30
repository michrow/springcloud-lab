package com.example.provider.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.provider.config.MultiDataSourceTestInitializer;
import com.example.provider.entity.Product;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProductMapperTest {

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private MultiDataSourceTestInitializer dataInitializer;

    @BeforeEach
    void setUp() {
        dataInitializer.reinitialize();
    }

    private static Long createdProductId;

    @BeforeAll
    static void setupAll(@Autowired ProductMapper mapper) {
        Product product = new Product();
        product.setName("Setup Product");
        product.setPrice(new BigDecimal("199.99"));
        product.setStock(50);
        product.setDescription("BeforeAll Setup");
        product.setCategory("Setup");
        product.setStatus(1);
        product.setCreateTime(LocalDateTime.now());
        product.setUpdateTime(LocalDateTime.now());
        mapper.insert(product);
        createdProductId = product.getId();
    }

    @AfterAll
    static void cleanupAll(@Autowired ProductMapper mapper) {
        if (createdProductId != null) {
            mapper.deleteById(createdProductId);
        }
    }

    @Test
    @Order(1)
    @DisplayName("查询单个商品")
    void testSelectById() {
        Product product = productMapper.selectById(1L);
        assertThat(product).isNotNull();
        assertThat(product.getName()).isEqualTo("iPhone 15 Pro");
        assertThat(product.getPrice()).isEqualByComparingTo(new BigDecimal("8999.00"));
        assertThat(product.getStock()).isEqualTo(100);
        assertThat(product.getCategory()).isIn("手机", "数码");
    }

    @Test
    @Order(2)
    @DisplayName("查询商品列表")
    void testSelectList() {
        List<Product> products = productMapper.selectList(null);
        assertThat(products).isNotEmpty();
        assertThat(products).hasSizeGreaterThanOrEqualTo(3);
    }

    @RepeatedTest(3)
    @DisplayName("重复测试：插入商品")
    void testInsert(RepetitionInfo info) {
        Product product = new Product();
        product.setName("Repeated Test Product " + info.getCurrentRepetition());
        product.setPrice(new BigDecimal("99.99"));
        product.setStock(50 + info.getCurrentRepetition());
        product.setDescription("Repeated Test Description");
        product.setCategory("Test");
        product.setStatus(1);
        product.setCreateTime(LocalDateTime.now());
        product.setUpdateTime(LocalDateTime.now());

        int result = productMapper.insert(product);
        assertThat(result).isEqualTo(1);
        assertThat(product.getId()).isNotNull();
        assertThat(product.getId()).isPositive();
    }

    @Nested
    @DisplayName("嵌套测试：分类查询")
    class CategoryQueryTests {

        @Test
        @DisplayName("按分类查询商品")
        void testSelectByCategory() {
            LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Product::getCategory, "手机");
            List<Product> products = productMapper.selectList(wrapper);
            assertThat(products).isNotEmpty();
            assertThat(products).allMatch(p -> p.getCategory().equals("手机"));
        }

        @Test
        @DisplayName("模糊查询分类")
        void testSelectByCategoryLike() {
            LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
            wrapper.like(Product::getCategory, "手");
            List<Product> products = productMapper.selectList(wrapper);
            assertThat(products).isNotEmpty();
            assertThat(products).allMatch(p -> p.getCategory().contains("手"));
        }
    }

    @Nested
    @DisplayName("嵌套测试：价格区间查询")
    class PriceRangeTests {

        @Test
        @DisplayName("价格区间查询 - 0-2000")
        void testSelectByPriceRange0to2000() {
            List<Product> products = selectByPriceRange(BigDecimal.ZERO, new BigDecimal("2000"));
            assertThat(products).isNotEmpty();
            assertThat(products).allMatch(p -> p.getPrice().compareTo(new BigDecimal("2000")) < 0);
        }

        @Test
        @DisplayName("价格区间查询 - 1000-5000")
        void testSelectByPriceRange1000to5000() {
            List<Product> products = selectByPriceRange(new BigDecimal("1000"), new BigDecimal("5000"));
            assertThat(products).isNotEmpty();
            assertThat(products).allMatch(p ->
                p.getPrice().compareTo(new BigDecimal("1000")) >= 0 &&
                p.getPrice().compareTo(new BigDecimal("5000")) < 0
            );
        }

        @Test
        @DisplayName("价格区间查询 - 5000以上")
        void testSelectByPriceRangeAbove5000() {
            List<Product> products = selectByPriceRange(new BigDecimal("5000"), new BigDecimal("99999"));
            assertThat(products).isNotEmpty();
            assertThat(products).allMatch(p -> p.getPrice().compareTo(new BigDecimal("5000")) >= 0);
        }

        private List<Product> selectByPriceRange(BigDecimal min, BigDecimal max) {
            LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
            wrapper.ge(Product::getPrice, min);
            wrapper.lt(Product::getPrice, max);
            return productMapper.selectList(wrapper);
        }
    }

    @Test
    @Order(4)
    @DisplayName("按ID查询商品1")
    void testSelectById1() {
        Product product = productMapper.selectById(1L);
        assertThat(product).isNotNull();
        assertThat(product.getId()).isEqualTo(1L);
    }

    @Test
    @Order(5)
    @DisplayName("按ID查询商品2")
    void testSelectById2() {
        Product product = productMapper.selectById(2L);
        assertThat(product).isNotNull();
        assertThat(product.getId()).isEqualTo(2L);
    }

    @Test
    @Order(6)
    @DisplayName("按ID查询商品3")
    void testSelectById3() {
        Product product = productMapper.selectById(3L);
        assertThat(product).isNotNull();
        assertThat(product.getId()).isEqualTo(3L);
    }

    @Test
    @Timeout(value = 5)
    @Order(7)
    @DisplayName("超时测试")
    void testWithTimeout() {
        Optional<Product> product = Optional.ofNullable(productMapper.selectById(1L));
        assertThat(product).isPresent();
    }

    @Test
    @Order(8)
    @DisplayName("Optional 断言测试")
    void testOptionalAssertion() {
        Optional<Product> product = Optional.ofNullable(productMapper.selectById(1L));
        assertThat(product).isPresent()
            .hasValueSatisfying(p -> {
                assertThat(p.getName()).isNotEmpty();
                assertThat(p.getPrice()).isPositive();
            });
    }

    @Test
    @Order(9)
    @DisplayName("集合深度断言测试")
    void testCollectionAssertions() {
        List<Product> products = productMapper.selectList(null);
        assertThat(products)
            .isNotEmpty()
            .hasSizeGreaterThan(2)
            .extracting(Product::getName)
            .contains("iPhone 15 Pro", "MacBook Pro 14")
            .allMatch(name -> name != null && !name.isEmpty());
    }

    @Test
    @Order(10)
    @DisplayName("流式断言测试")
    void testStreamAssertions() {
        List<Product> products = productMapper.selectList(null);
        assertThat(products.stream()
            .map(Product::getPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add))
            .isGreaterThan(new BigDecimal("1000"));
    }

    @Test
    @Order(11)
    @DisplayName("多属性断言测试")
    void testMultiplePropertyAssertions() {
        Product product = productMapper.selectById(1L);
        assertThat(product.getName()).isNotEmpty();
        assertThat(product.getPrice()).isPositive();
        assertThat(product.getStock()).isGreaterThan(0);
    }
}