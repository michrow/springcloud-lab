package com.example.provider.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.provider.config.MultiDataSourceTestInitializer;
import com.example.provider.entity.OrderInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OrderInfoMapperTest {

    @Autowired
    private OrderInfoMapper orderInfoMapper;

    @Autowired
    private MultiDataSourceTestInitializer dataInitializer;

    @BeforeEach
    void setUp() {
        dataInitializer.reinitialize();
    }

    @Test
    void testSelectById() {
        OrderInfo order = orderInfoMapper.selectById(1L);
        assertThat(order).isNotNull();
        assertThat(order.getOrderNo()).isEqualTo("ORD20240101001");
        assertThat(order.getUserId()).isEqualTo(1L);
        assertThat(order.getTotalAmount()).isEqualByComparingTo(new BigDecimal("10898.00"));
    }

    @Test
    void testSelectList() {
        List<OrderInfo> orders = orderInfoMapper.selectList(null);
        assertThat(orders).hasSize(2);
    }

    @Test
    void testInsert() {
        OrderInfo order = new OrderInfo();
        order.setOrderNo("ORD20240101003");
        order.setUserId(3L);
        order.setTotalAmount(new BigDecimal("2999.00"));
        order.setStatus(0);
        order.setRemark("New order");
        
        int result = orderInfoMapper.insert(order);
        assertThat(result).isEqualTo(1);
        assertThat(order.getId()).isNotNull();
        
        OrderInfo saved = orderInfoMapper.selectById(order.getId());
        assertThat(saved.getOrderNo()).isEqualTo("ORD20240101003");
        assertThat(saved.getUserId()).isEqualTo(3L);
    }

    @Test
    void testUpdate() {
        OrderInfo order = orderInfoMapper.selectById(1L);
        order.setStatus(2);
        order.setRemark("Updated remark");
        
        int result = orderInfoMapper.updateById(order);
        assertThat(result).isEqualTo(1);
        
        OrderInfo updated = orderInfoMapper.selectById(1L);
        assertThat(updated.getStatus()).isEqualTo(2);
        assertThat(updated.getRemark()).isEqualTo("Updated remark");
    }

    @Test
    void testDelete() {
        int result = orderInfoMapper.deleteById(1L);
        assertThat(result).isEqualTo(1);
        
        OrderInfo deleted = orderInfoMapper.selectById(1L);
        assertThat(deleted).isNull();
    }

    @Test
    void testSelectByOrderNo() {
        LambdaQueryWrapper<OrderInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderInfo::getOrderNo, "ORD20240101002");
        OrderInfo order = orderInfoMapper.selectOne(wrapper);
        
        assertThat(order).isNotNull();
        assertThat(order.getUserId()).isEqualTo(2L);
        assertThat(order.getTotalAmount()).isEqualByComparingTo(new BigDecimal("14999.00"));
    }

    @Test
    void testSelectByUserId() {
        LambdaQueryWrapper<OrderInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderInfo::getUserId, 1L);
        List<OrderInfo> orders = orderInfoMapper.selectList(wrapper);
        
        assertThat(orders).hasSize(1);
        assertThat(orders.get(0).getOrderNo()).isEqualTo("ORD20240101001");
    }

    @Test
    void testSelectByStatus() {
        LambdaQueryWrapper<OrderInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderInfo::getStatus, 0);
        List<OrderInfo> orders = orderInfoMapper.selectList(wrapper);
        
        assertThat(orders).hasSize(1);
        assertThat(orders.get(0).getOrderNo()).isEqualTo("ORD20240101002");
    }

    @Test
    void testSelectByTotalAmountGreaterThan() {
        LambdaQueryWrapper<OrderInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.gt(OrderInfo::getTotalAmount, new BigDecimal("10000"));
        List<OrderInfo> orders = orderInfoMapper.selectList(wrapper);
        
        assertThat(orders).hasSize(2);
        assertThat(orders.get(0).getOrderNo()).isEqualTo("ORD20240101001");
    }
}