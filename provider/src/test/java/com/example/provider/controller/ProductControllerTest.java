package com.example.provider.controller;

import com.example.provider.dto.ProductDTO;
import com.example.provider.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private ProductService productService;

    @InjectMocks
    private ProductController productController;

    @Captor
    private ArgumentCaptor<ProductDTO> productCaptor;

    private ProductDTO testProduct;

    @BeforeEach
    void setUp() {
        testProduct = new ProductDTO();
        testProduct.setId(1L);
        testProduct.setName("iPhone 15 Pro");
        testProduct.setPrice(new BigDecimal("8999.00"));
        testProduct.setStock(100);
        testProduct.setDescription("Test Product");
        testProduct.setCategory("手机");
        testProduct.setStatus(1);
    }

    @Nested
    @DisplayName("GET /api/products - 获取商品列表")
    class ListProductsTests {

        @Test
        @DisplayName("商品列表为空")
        void testListProducts_Empty() {
            when(productService.listProducts()).thenReturn(List.of());

            ResponseEntity<List<ProductDTO>> response = productController.listProducts();

            assertThat(response.getStatusCode().value()).isEqualTo(200);
            assertThat(response.getBody()).isEmpty();
            verify(productService).listProducts();
        }

        @Test
        @DisplayName("商品列表返回多个商品")
        void testListProducts_Success() {
            ProductDTO product2 = new ProductDTO();
            product2.setId(2L);
            product2.setName("MacBook Pro");
            product2.setPrice(new BigDecimal("14999.00"));
            product2.setStock(50);
            product2.setCategory("电脑");
            product2.setStatus(1);

            when(productService.listProducts()).thenReturn(List.of(testProduct, product2));

            ResponseEntity<List<ProductDTO>> response = productController.listProducts();

            assertThat(response.getStatusCode().value()).isEqualTo(200);
            assertThat(response.getBody()).hasSize(2);
            assertThat(response.getBody().get(0).getName()).isEqualTo("iPhone 15 Pro");
            verify(productService).listProducts();
        }
    }

    @Nested
    @DisplayName("GET /api/products/{id} - 获取单个商品")
    class GetProductTests {

        @Test
        @DisplayName("商品存在返回200")
        void testGetProduct_Success() {
            when(productService.getProductById(1L)).thenReturn(testProduct);

            ResponseEntity<ProductDTO> response = productController.getProduct(1L);

            assertThat(response.getStatusCode().value()).isEqualTo(200);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getName()).isEqualTo("iPhone 15 Pro");
            verify(productService).getProductById(1L);
        }

        @Test
        @DisplayName("商品不存在返回404")
        void testGetProduct_NotFound() {
            when(productService.getProductById(999L)).thenReturn(null);

            ResponseEntity<ProductDTO> response = productController.getProduct(999L);

            assertThat(response.getStatusCode().value()).isEqualTo(404);
            verify(productService).getProductById(999L);
        }
    }

    @Nested
    @DisplayName("POST /api/products - 创建商品")
    class CreateProductTests {

        @Test
        @DisplayName("创建商品成功返回200")
        void testCreateProduct_Success() {
            when(productService.createProduct(any(ProductDTO.class))).thenReturn(true);

            ProductDTO newProduct = new ProductDTO();
            newProduct.setName("New Product");
            newProduct.setPrice(new BigDecimal("1999.00"));
            newProduct.setStock(50);
            newProduct.setCategory("配件");

            ResponseEntity<Boolean> response = productController.createProduct(newProduct);

            assertThat(response.getStatusCode().value()).isEqualTo(200);
            assertThat(response.getBody()).isTrue();

            verify(productService).createProduct(productCaptor.capture());
            assertThat(productCaptor.getValue().getName()).isEqualTo("New Product");
        }

        @Test
        @DisplayName("创建商品返回Service结果")
        void testCreateProduct_ReturnsServiceResult() {
            when(productService.createProduct(any(ProductDTO.class))).thenReturn(true);

            ProductDTO newProduct = new ProductDTO();
            newProduct.setName("New Product");
            newProduct.setPrice(new BigDecimal("1999.00"));
            newProduct.setStock(50);
            newProduct.setCategory("配件");

            ResponseEntity<Boolean> response = productController.createProduct(newProduct);

            assertThat(response.getStatusCode().value()).isEqualTo(200);
            assertThat(response.getBody()).isTrue();

            verify(productService).createProduct(productCaptor.capture());
            assertThat(productCaptor.getValue().getName()).isEqualTo("New Product");
        }
    }

    @Nested
    @DisplayName("PUT /api/products - 更新商品")
    class UpdateProductTests {

        @Test
        @DisplayName("更新商品成功返回200")
        void testUpdateProduct_Success() {
            when(productService.updateProduct(any(ProductDTO.class))).thenReturn(true);

            ProductDTO updateData = new ProductDTO();
            updateData.setId(1L);
            updateData.setName("Updated iPhone");
            updateData.setPrice(new BigDecimal("7999.00"));

            ResponseEntity<Boolean> response = productController.updateProduct(1L, updateData);

            assertThat(response.getStatusCode().value()).isEqualTo(200);
            assertThat(response.getBody()).isTrue();

            verify(productService).updateProduct(productCaptor.capture());
            assertThat(productCaptor.getValue().getName()).isEqualTo("Updated iPhone");
        }

        @Test
        @DisplayName("更新商品返回Service结果")
        void testUpdateProduct_ReturnsServiceResult() {
            when(productService.updateProduct(any(ProductDTO.class))).thenReturn(true);

            ProductDTO updateData = new ProductDTO();
            updateData.setId(1L);
            updateData.setName("Updated iPhone");
            updateData.setPrice(new BigDecimal("7999.00"));

            ResponseEntity<Boolean> response = productController.updateProduct(1L, updateData);

            assertThat(response.getStatusCode().value()).isEqualTo(200);
            assertThat(response.getBody()).isTrue();

            verify(productService).updateProduct(productCaptor.capture());
            assertThat(productCaptor.getValue().getName()).isEqualTo("Updated iPhone");
        }
    }

    @Nested
    @DisplayName("DELETE /api/products/{id} - 删除商品")
    class DeleteProductTests {

        @Test
        @DisplayName("删除商品成功返回200")
        void testDeleteProduct_Success() {
            when(productService.deleteProduct(1L)).thenReturn(true);

            ResponseEntity<Boolean> response = productController.deleteProduct(1L);

            assertThat(response.getStatusCode().value()).isEqualTo(200);
            assertThat(response.getBody()).isTrue();
            verify(productService).deleteProduct(1L);
        }

        @Test
        @DisplayName("删除商品返回Service结果")
        void testDeleteProduct_ReturnsServiceResult() {
            when(productService.deleteProduct(1L)).thenReturn(true);

            ResponseEntity<Boolean> response = productController.deleteProduct(1L);

            assertThat(response.getStatusCode().value()).isEqualTo(200);
            assertThat(response.getBody()).isTrue();
            verify(productService).deleteProduct(1L);
        }
    }

    @Nested
    @DisplayName("Mock 验证模式测试")
    class VerificationTests {

        @Test
        @DisplayName("验证方法调用次数 - times")
        void testVerifyTimes() {
            when(productService.getProductById(anyLong())).thenReturn(testProduct);

            productController.getProduct(1L);
            productController.getProduct(1L);
            productController.getProduct(1L);

            verify(productService, times(3)).getProductById(1L);
        }

        @Test
        @DisplayName("验证方法调用次数 - atLeastOnce")
        void testVerifyAtLeastOnce() {
            when(productService.getProductById(anyLong())).thenReturn(testProduct);

            productController.getProduct(1L);
            productController.getProduct(1L);

            verify(productService, atLeastOnce()).getProductById(1L);
        }

        @Test
        @DisplayName("验证方法调用次数 - never")
        void testVerifyNever() {
            when(productService.listProducts()).thenReturn(List.of());

            productController.listProducts();

            verify(productService, never()).getProductById(anyLong());
        }
    }
}
