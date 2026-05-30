package com.example.provider.service;

import com.example.provider.entity.Product;
import com.example.provider.mapper.ProductMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OrderServiceTest {

    @Mock
    private ProductMapper productMapper;

    private static Product testProduct;

    @BeforeEach
    void setUp() {
        testProduct = new Product();
        testProduct.setId(1L);
        testProduct.setName("iPhone 15 Pro");
        testProduct.setPrice(new BigDecimal("8999.00"));
        testProduct.setStock(100);
    }

    @Nested
    @DisplayName("嵌套测试：基础 Mock")
    class BasicMockTests {

        @Test
        @DisplayName("Mock - 查询商品")
        void testSelectById() {
            when(productMapper.selectById(1L)).thenReturn(testProduct);

            Product product = productMapper.selectById(1L);
            assertThat(product).isNotNull();
            assertThat(product.getName()).isEqualTo("iPhone 15 Pro");

            verify(productMapper).selectById(1L);
        }

        @Test
        @DisplayName("Mock - 插入商品")
        void testInsert() {
            Product newProduct = new Product();
            newProduct.setName("New Product");
            newProduct.setPrice(new BigDecimal("1999.00"));

            when(productMapper.insert(any(Product.class))).thenReturn(1);

            int result = productMapper.insert(newProduct);
            assertThat(result).isEqualTo(1);

            verify(productMapper).insert(any(Product.class));
        }

        @Test
        @DisplayName("Mock - 更新商品")
        void testUpdate() {
            when(productMapper.updateById(any(Product.class))).thenReturn(1);

            testProduct.setName("Updated Name");
            int result = productMapper.updateById(testProduct);
            assertThat(result).isEqualTo(1);

            verify(productMapper).updateById(testProduct);
        }

        @Test
        @DisplayName("Mock - 删除商品")
        void testDelete() {
            when(productMapper.deleteById(1L)).thenReturn(1);

            int result = productMapper.deleteById(1L);
            assertThat(result).isEqualTo(1);

            verify(productMapper).deleteById(1L);
        }
    }

    @Nested
    @DisplayName("嵌套测试：Answer 动态返回")
    class AnswerTests {

        @Test
        @DisplayName("Answer - 动态返回不同商品价格")
        void testAnswerWithDynamicReturn() {
            when(productMapper.selectById(anyLong())).thenAnswer(invocation -> {
                Long id = invocation.getArgument(0);
                Product product = new Product();
                product.setId(id);
                product.setName("Product " + id);
                product.setPrice(BigDecimal.valueOf(id * 100));
                return product;
            });

            Product p1 = productMapper.selectById(1L);
            assertThat(p1.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(100));

            Product p2 = productMapper.selectById(2L);
            assertThat(p2.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(200));
        }

        @Test
        @DisplayName("Answer - 计算逻辑")
        void testAnswerWithCalculation() {
            when(productMapper.selectById(anyLong())).thenAnswer(invocation -> {
                Long id = invocation.getArgument(0);
                Product product = new Product();
                product.setId(id);
                product.setPrice(BigDecimal.valueOf(id * 100 + 50));
                product.setStock((int) (id * 10));
                return product;
            });

            Product p = productMapper.selectById(5L);
            assertThat(p.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(550));
            assertThat(p.getStock()).isEqualTo(50);
        }
    }

    @Nested
    @DisplayName("嵌套测试：验证模式")
    class VerificationModesTests {

        @Test
        @DisplayName("验证调用次数 - times")
        void testVerifyTimes() {
            when(productMapper.selectById(anyLong())).thenReturn(testProduct);

            productMapper.selectById(1L);
            productMapper.selectById(1L);
            productMapper.selectById(1L);

            verify(productMapper, times(3)).selectById(1L);
        }

        @Test
        @DisplayName("验证调用次数 - atLeastOnce")
        void testVerifyAtLeastOnce() {
            when(productMapper.selectById(anyLong())).thenReturn(testProduct);

            productMapper.selectById(1L);
            productMapper.selectById(1L);

            verify(productMapper, atLeastOnce()).selectById(1L);
        }

        @Test
        @DisplayName("验证调用次数 - atMost")
        void testVerifyAtMost() {
            when(productMapper.selectById(anyLong())).thenReturn(testProduct);

            productMapper.selectById(1L);

            verify(productMapper, atMost(2)).selectById(1L);
        }

        @Test
        @DisplayName("验证调用次数 - never")
        void testVerifyNever() {
            productMapper.selectById(1L);

            verify(productMapper, never()).selectById(999L);
        }

        @Test
        @DisplayName("验证调用次数 - only")
        void testVerifyOnly() {
            when(productMapper.selectById(1L)).thenReturn(testProduct);

            productMapper.selectById(1L);

            verify(productMapper, only()).selectById(1L);
        }
    }

    @Nested
    @DisplayName("嵌套测试：异步测试")
    class AsyncTests {

        @Test
        @DisplayName("CompletableFuture 异步测试")
        void testAsyncOperation() throws Exception {
            CompletableFuture<Product> future = CompletableFuture.supplyAsync(() -> {
                Product product = new Product();
                product.setId(1L);
                product.setName("Async Product");
                product.setPrice(new BigDecimal("99.99"));
                return product;
            });

            Product result = future.get(5, TimeUnit.SECONDS);
            assertThat(result).isNotNull();
            assertThat(result.getName()).isEqualTo("Async Product");
        }
    }

    @Nested
    @DisplayName("嵌套测试：AssertJ 断言")
    class AssertJTests {

        @Test
        @DisplayName("字符串深度断言")
        void testStringAssertions() {
            when(productMapper.selectById(1L)).thenReturn(testProduct);

            Product product = productMapper.selectById(1L);
            assertThat(product.getName())
                .isNotBlank()
                .contains("iPhone")
                .startsWith("iPhone")
                .hasSizeGreaterThan(5);
        }

        @Test
        @DisplayName("时间断言")
        void testDateAssertions() {
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            assertThat(now)
                .isBefore(java.time.LocalDateTime.now().plusSeconds(1))
                .isAfter(java.time.LocalDateTime.now().minusSeconds(1));
        }
    }
}