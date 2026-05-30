package com.example.provider.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.provider.entity.OrderInfo;
import com.example.provider.entity.OrderItem;
import com.example.provider.entity.Product;
import com.example.provider.mapper.OrderInfoMapper;
import com.example.provider.mapper.OrderItemMapper;
import com.example.provider.mapper.ProductMapper;
import com.example.provider.service.OrderService;
import com.example.provider.service.ProductService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration-test")
//@EnabledIfSystemProperty(named = "run.integration.tests", matches = "true")
@Transactional
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderInfoMapper orderInfoMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    @Autowired
    private ProductMapper productMapper;

    @MockBean
    private ProductService productService;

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
    @DisplayName("POST /api/orders - 创建订单成功")
    void testCreateOrder_Success() throws Exception {
        when(productService.getById(testProduct.getId())).thenReturn(testProduct);
        when(productService.reduceStock(any(), any())).thenReturn(true);

        String requestBody = """
            {
                "userId": 1001,
                "remark": "Integration test order",
                "items": [
                    {"productId": %d, "quantity": 2}
                ]
            }
            """.formatted(testProduct.getId());

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.orderNo").exists())
            .andExpect(jsonPath("$.orderNo").isNotEmpty())
            .andExpect(jsonPath("$.userId").value(1001))
            .andExpect(jsonPath("$.status").value(0))
            .andExpect(jsonPath("$.statusDesc").value("待支付"))
            .andExpect(jsonPath("$.totalAmount").isNumber())
            .andExpect(jsonPath("$.remark").value("Integration test order"));

        Long orderId = orderInfoMapper.selectList(null).stream()
                .filter(o -> o.getRemark().equals("Integration test order"))
                .findFirst()
                .map(OrderInfo::getId)
                .orElse(null);

        assertThat(orderId).isNotNull();

        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId)
        );
        assertThat(items).hasSize(1);
        assertThat(items.get(0).getQuantity()).isEqualTo(2);
        assertThat(items.get(0).getProductId()).isEqualTo(testProduct.getId());
    }

    @Test
    @Order(2)
    @DisplayName("POST /api/orders - 商品不存在返回400")
    void testCreateOrder_ProductNotFound() throws Exception {
        when(productService.getById(any())).thenReturn(null);

        String requestBody = """
            {
                "userId": 1001,
                "items": [
                    {"productId": 99999, "quantity": 1}
                ]
            }
            """;

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isBadRequest());
    }

    @Test
    @Order(3)
    @DisplayName("POST /api/orders - 库存不足返回400")
    void testCreateOrder_InsufficientStock() throws Exception {
        Product lowStockProduct = new Product();
        lowStockProduct.setName("Low Stock Product");
        lowStockProduct.setPrice(new BigDecimal("50.00"));
        lowStockProduct.setStock(1);
        lowStockProduct.setCategory("Test");
        lowStockProduct.setStatus(1);
        lowStockProduct.setCreateTime(LocalDateTime.now());
        lowStockProduct.setUpdateTime(LocalDateTime.now());
        productMapper.insert(lowStockProduct);

        when(productService.getById(lowStockProduct.getId())).thenReturn(lowStockProduct);
        when(productService.reduceStock(any(), any())).thenReturn(true);

        String requestBody = """
            {
                "userId": 1001,
                "items": [
                    {"productId": %d, "quantity": 10}
                ]
            }
            """.formatted(lowStockProduct.getId());

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isBadRequest());

        productMapper.deleteById(lowStockProduct.getId());
    }

    @Test
    @Order(4)
    @DisplayName("GET /api/orders/{id} - 订单存在返回200")
    void testGetOrder_Success() throws Exception {
        OrderInfo order = createTestOrder();

        mockMvc.perform(get("/api/orders/" + order.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(order.getId()))
            .andExpect(jsonPath("$.orderNo").value(order.getOrderNo()))
            .andExpect(jsonPath("$.userId").value(order.getUserId()));
    }

    @Test
    @Order(5)
    @DisplayName("GET /api/orders/{id} - 订单不存在返回404")
    void testGetOrder_NotFound() throws Exception {
        mockMvc.perform(get("/api/orders/99999"))
            .andExpect(status().isNotFound());
    }

    @Test
    @Order(6)
    @DisplayName("GET /api/orders/no/{orderNo} - 根据订单号查询成功")
    void testGetOrderByNo_Success() throws Exception {
        OrderInfo order = createTestOrder();

        mockMvc.perform(get("/api/orders/no/" + order.getOrderNo()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.orderNo").value(order.getOrderNo()))
            .andExpect(jsonPath("$.userId").value(order.getUserId()));
    }

    @Test
    @Order(7)
    @DisplayName("GET /api/orders/no/{orderNo} - 订单号不存在返回404")
    void testGetOrderByNo_NotFound() throws Exception {
        mockMvc.perform(get("/api/orders/no/NONEXISTENT"))
            .andExpect(status().isNotFound());
    }

    @Test
    @Order(8)
    @DisplayName("GET /api/orders/user/{userId} - 查询用户订单列表")
    void testListOrdersByUserId() throws Exception {
        OrderInfo order1 = createTestOrder();
        order1.setOrderNo("ORD_LIST_TEST_001");
        orderInfoMapper.updateById(order1);

        OrderInfo order2 = new OrderInfo();
        order2.setOrderNo("ORD_LIST_TEST_002");
        order2.setUserId(1001L);
        order2.setTotalAmount(new BigDecimal("199.99"));
        order2.setStatus(1);
        order2.setCreateTime(LocalDateTime.now());
        order2.setUpdateTime(LocalDateTime.now());
        orderInfoMapper.insert(order2);

        mockMvc.perform(get("/api/orders/user/1001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @Order(9)
    @DisplayName("GET /api/orders/user/{userId} - 用户无订单返回空列表")
    void testListOrdersByUserId_Empty() throws Exception {
        mockMvc.perform(get("/api/orders/user/99999"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(0));
    }

    private OrderInfo createTestOrder() {
        OrderInfo order = new OrderInfo();
        order.setOrderNo("ORD_INTEGRATION_" + System.currentTimeMillis());
        order.setUserId(1001L);
        order.setTotalAmount(new BigDecimal("299.97"));
        order.setStatus(0);
        order.setRemark("Test order for integration");
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderInfoMapper.insert(order);
        return order;
    }
}
