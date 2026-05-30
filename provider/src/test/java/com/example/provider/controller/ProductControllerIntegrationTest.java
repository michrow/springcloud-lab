package com.example.provider.controller;

import com.example.provider.entity.Product;
import com.example.provider.mapper.ProductMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration-test")
@Transactional
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductMapper productMapper;

    private Product testProduct;

    @BeforeEach
    void setUp() {
        testProduct = new Product();
        testProduct.setName("Test Product");
        testProduct.setPrice(new BigDecimal("99.99"));
        testProduct.setStock(100);
        testProduct.setCategory("Test");
        testProduct.setStatus(1);
        testProduct.setCreateTime(LocalDateTime.now());
        testProduct.setUpdateTime(LocalDateTime.now());
        productMapper.insert(testProduct);
    }

    @AfterEach
    void tearDown() {
        if (testProduct != null && testProduct.getId() != null) {
            productMapper.deleteById(testProduct.getId());
        }
    }

    @Test
    @Order(1)
    @DisplayName("GET /api/products - 获取商品列表")
    void testListProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    @Order(2)
    @DisplayName("GET /api/products/{id} - 商品存在返回200")
    void testGetProduct_Success() throws Exception {
        mockMvc.perform(get("/api/products/" + testProduct.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(testProduct.getId()))
            .andExpect(jsonPath("$.name").value(testProduct.getName()));
    }

    @Test
    @Order(3)
    @DisplayName("GET /api/products/{id} - 商品不存在返回404")
    void testGetProduct_NotFound() throws Exception {
        mockMvc.perform(get("/api/products/99999"))
            .andExpect(status().isNotFound());
    }

    @Test
    @Order(4)
    @DisplayName("POST /api/products - 创建商品成功")
    void testCreateProduct_Success() throws Exception {
        String requestBody = """
            {
                "name": "New Product",
                "price": 199.99,
                "stock": 50,
                "category": "New Category",
                "status": 1
            }
            """;

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").value(true));

        List<Product> products = productMapper.selectList(null);
        boolean found = products.stream().anyMatch(p -> p.getName().equals("New Product"));
        assertThat(found).isTrue();
    }

    @Test
    @Order(5)
    @DisplayName("PUT /api/products/{id} - 更新商品成功")
    void testUpdateProduct_Success() throws Exception {
        String requestBody = """
            {
                "name": "Updated Product",
                "price": 299.99,
                "stock": 80,
                "category": "Updated Category",
                "status": 1
            }
            """;

        mockMvc.perform(put("/api/products/" + testProduct.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").value(true));

        Product updated = productMapper.selectById(testProduct.getId());
        assertThat(updated.getName()).isEqualTo("Updated Product");
        assertThat(updated.getPrice()).isEqualByComparingTo(new BigDecimal("299.99"));
    }

    @Test
    @Order(6)
    @DisplayName("DELETE /api/products/{id} - 删除商品成功")
    void testDeleteProduct_Success() throws Exception {
        mockMvc.perform(delete("/api/products/" + testProduct.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").value(true));

        Product deleted = productMapper.selectById(testProduct.getId());
        assertThat(deleted).isNull();
    }

    @Test
    @Order(7)
    @DisplayName("GET /api/products - 查询返回非空列表")
    void testListProducts_NotEmpty() throws Exception {
        mockMvc.perform(get("/api/products"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(4));
    }
}
