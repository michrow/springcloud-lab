package com.example.provider.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.provider.config.MultiDataSourceTestInitializer;
import com.example.provider.entity.OrderItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OrderItemMapperTest {

    @Autowired
    private OrderItemMapper orderItemMapper;

    @Autowired
    private MultiDataSourceTestInitializer dataInitializer;

    @BeforeEach
    void setUp() {
        dataInitializer.reinitialize();
    }

    @Test
    void testSelectById() {
        OrderItem item = orderItemMapper.selectById(1L);
        assertThat(item).isNotNull();
        assertThat(item.getOrderId()).isEqualTo(1L);
        assertThat(item.getProductId()).isEqualTo(1L);
        assertThat(item.getProductName()).isEqualTo("iPhone 15 Pro");
        assertThat(item.getPrice()).isEqualByComparingTo(new BigDecimal("8999.00"));
        assertThat(item.getQuantity()).isEqualTo(1);
    }

    @Test
    void testSelectList() {
        List<OrderItem> items = orderItemMapper.selectList(null);
        assertThat(items).hasSize(3);
    }

    @Test
    void testInsert() {
        OrderItem item = new OrderItem();
        item.setOrderId(1L);
        item.setProductId(2L);
        item.setProductName("MacBook Pro 14");
        item.setPrice(new BigDecimal("14999.00"));
        item.setQuantity(1);
        item.setSubTotal(new BigDecimal("14999.00"));
        
        int result = orderItemMapper.insert(item);
        assertThat(result).isEqualTo(1);
        assertThat(item.getId()).isNotNull();
        
        OrderItem saved = orderItemMapper.selectById(item.getId());
        assertThat(saved.getProductName()).isEqualTo("MacBook Pro 14");
        assertThat(saved.getQuantity()).isEqualTo(1);
    }

    @Test
    void testUpdate() {
        OrderItem item = orderItemMapper.selectById(1L);
        item.setQuantity(2);
        item.setSubTotal(new BigDecimal("17998.00"));
        
        int result = orderItemMapper.updateById(item);
        assertThat(result).isEqualTo(1);
        
        OrderItem updated = orderItemMapper.selectById(1L);
        assertThat(updated.getQuantity()).isEqualTo(2);
        assertThat(updated.getSubTotal()).isEqualByComparingTo(new BigDecimal("17998.00"));
    }

    @Test
    void testDelete() {
        int result = orderItemMapper.deleteById(1L);
        assertThat(result).isEqualTo(1);
        
        OrderItem deleted = orderItemMapper.selectById(1L);
        assertThat(deleted).isNull();
    }

    @Test
    void testSelectByOrderId() {
        LambdaQueryWrapper<OrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderItem::getOrderId, 1L);
        List<OrderItem> items = orderItemMapper.selectList(wrapper);
        
        assertThat(items).hasSize(2);
    }

    @Test
    void testSelectByProductId() {
        LambdaQueryWrapper<OrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderItem::getProductId, 1L);
        List<OrderItem> items = orderItemMapper.selectList(wrapper);
        
        assertThat(items).hasSize(1);
        assertThat(items.get(0).getProductName()).isEqualTo("iPhone 15 Pro");
    }

    @Test
    void testSelectByProductIdTODO() {
        LambdaQueryWrapper<OrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderItem::getProductId, 1L);
        List<OrderItem> items = orderItemMapper.selectList(wrapper);
        
        assertThat(items).hasSize(1);
        assertThat(items.get(0).getProductName()).isEqualTo("iPhone 15 Pro");
    }

    @Test
    void testSelectByQuantityGreaterThan() {
        LambdaQueryWrapper<OrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(OrderItem::getQuantity, 1);
        List<OrderItem> items = orderItemMapper.selectList(wrapper);
        
        assertThat(items).hasSize(3);
    }

    @Test
    void testSelectBySubTotalGreaterThan() {
        LambdaQueryWrapper<OrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.gt(OrderItem::getSubTotal, new BigDecimal("5000"));
        List<OrderItem> items = orderItemMapper.selectList(wrapper);
        
        assertThat(items).hasSize(2);
    }

    @Test
    void testCalculateOrderTotal() {
        LambdaQueryWrapper<OrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderItem::getOrderId, 1L);
        List<OrderItem> items = orderItemMapper.selectList(wrapper);

        BigDecimal total = items.stream()
                .map(OrderItem::getSubTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertThat(total).isEqualByComparingTo(new BigDecimal("10898.00"));
    }

    @Test
    void testInsertBatch() {
        List<OrderItem> items = List.of(
            createOrderItem(1L, 1L, "iPhone 15 Pro", new BigDecimal("8999.00"), 1, new BigDecimal("8999.00")),
            createOrderItem(1L, 2L, "MacBook Pro 14", new BigDecimal("14999.00"), 1, new BigDecimal("14999.00"))
        );

        int result = orderItemMapper.insertBatch(items);
        assertThat(result).isEqualTo(2);

        LambdaQueryWrapper<OrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderItem::getOrderId, 1L);
        List<OrderItem> savedItems = orderItemMapper.selectList(wrapper);

        assertThat(savedItems).hasSizeGreaterThanOrEqualTo(2);
    }

    private OrderItem createOrderItem(Long orderId, Long productId, String productName,
                                     BigDecimal price, Integer quantity, BigDecimal subTotal) {
        OrderItem item = new OrderItem();
        item.setOrderId(orderId);
        item.setProductId(productId);
        item.setProductName(productName);
        item.setPrice(price);
        item.setQuantity(quantity);
        item.setSubTotal(subTotal);
        return item;
    }
}