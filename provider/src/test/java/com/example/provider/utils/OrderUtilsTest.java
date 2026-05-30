package com.example.provider.utils;

import org.junit.jupiter.api.*;

import static org.assertj.core.api.Assertions.assertThat;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OrderUtilsTest {

    @Test
    @Order(1)
    @DisplayName("生成订单号 - 验证格式")
    void testGenerateOrderNo() {
        String orderNo = OrderUtils.generateOrderNo();
        assertThat(orderNo).isNotNull();
        assertThat(orderNo).startsWith("ORD");
        assertThat(orderNo).hasSizeGreaterThan(10);
    }

    @Test
    @Order(2)
    @DisplayName("生成订单号 - 唯一性")
    void testGenerateOrderNoUniqueness() {
        String orderNo1 = OrderUtils.generateOrderNo();
        String orderNo2 = OrderUtils.generateOrderNo();
        assertThat(orderNo1).isNotEqualTo(orderNo2);
    }

    @Test
    @Order(3)
    @DisplayName("验证订单号 - 正确格式")
    void testIsValidOrderNo_Valid() {
        assertThat(OrderUtils.isValidOrderNo("ORD1234567890")).isTrue();
        assertThat(OrderUtils.isValidOrderNo("ORD" + System.currentTimeMillis())).isTrue();
    }

    @Test
    @Order(4)
    @DisplayName("验证订单号 - 错误格式")
    void testIsValidOrderNo_Invalid() {
        assertThat(OrderUtils.isValidOrderNo("INVALID123")).isFalse();
        assertThat(OrderUtils.isValidOrderNo("")).isFalse();
        assertThat(OrderUtils.isValidOrderNo(null)).isFalse();
    }

    @Test
    @Order(5)
    @DisplayName("格式化订单状态")
    void testFormatOrderStatus() {
        assertThat(OrderUtils.formatOrderStatus(0)).isEqualTo("待支付");
        assertThat(OrderUtils.formatOrderStatus(1)).isEqualTo("已支付");
        assertThat(OrderUtils.formatOrderStatus(2)).isEqualTo("已发货");
        assertThat(OrderUtils.formatOrderStatus(3)).isEqualTo("已完成");
        assertThat(OrderUtils.formatOrderStatus(4)).isEqualTo("已取消");
    }

    @Test
    @Order(6)
    @DisplayName("格式化订单状态 - 未知状态")
    void testFormatOrderStatus_Unknown() {
        assertThat(OrderUtils.formatOrderStatus(99)).isEqualTo("未知状态");
        assertThat(OrderUtils.formatOrderStatus(null)).isEqualTo("未知状态");
    }

    @Test
    @Order(7)
    @DisplayName("掩码订单号")
    void testMaskOrderNo() {
        assertThat(OrderUtils.maskOrderNo("ORD1234567890")).isEqualTo("ORD1****7890");
        assertThat(OrderUtils.maskOrderNo("SHORT")).isEqualTo("SHORT");
        assertThat(OrderUtils.maskOrderNo(null)).isNull();
    }

    @Test
    @Order(8)
    @DisplayName("获取当前时间")
    void testGetCurrentTime() {
        assertThat(OrderUtils.getCurrentTime()).isNotNull();
        assertThat(OrderUtils.getCurrentTime()).isBeforeOrEqualTo(java.time.LocalDateTime.now().plusSeconds(1));
    }

    @Nested
    @DisplayName("嵌套测试：订单号生成")
    class OrderNoGenerationTests {

        @Test
        @DisplayName("订单号包含时间戳")
        void testOrderNoContainsTimestamp() {
            String orderNo = OrderUtils.generateOrderNo();
            assertThat(orderNo).matches("ORD.*\\d{13}.*");
        }

        @Test
        @DisplayName("订单号长度验证")
        void testOrderNoLength() {
            String orderNo = OrderUtils.generateOrderNo();
            assertThat(orderNo.length()).isBetween(15, 30);
        }
    }

    @Nested
    @DisplayName("嵌套测试：订单状态判断")
    class OrderStatusTests {

        @Test
        @DisplayName("待支付状态")
        void testPendingPayment() {
            assertThat(OrderUtils.formatOrderStatus(0)).isEqualTo("待支付");
        }

        @Test
        @DisplayName("已支付状态")
        void testPaid() {
            assertThat(OrderUtils.formatOrderStatus(1)).isEqualTo("已支付");
        }

        @Test
        @DisplayName("已发货状态")
        void testShipped() {
            assertThat(OrderUtils.formatOrderStatus(2)).isEqualTo("已发货");
        }

        @Test
        @DisplayName("已完成状态")
        void testCompleted() {
            assertThat(OrderUtils.formatOrderStatus(3)).isEqualTo("已完成");
        }

        @Test
        @DisplayName("已取消状态")
        void testCancelled() {
            assertThat(OrderUtils.formatOrderStatus(4)).isEqualTo("已取消");
        }
    }
}