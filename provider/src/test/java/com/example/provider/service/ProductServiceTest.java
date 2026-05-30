package com.example.provider.service;

import com.example.provider.dto.ProductDTO;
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
class ProductServiceTest {

    @Autowired
    private ProductService productService;

    @Test
    void testListProducts() {
        List<ProductDTO> products = productService.listProducts();
        assertThat(products).isNotNull();
        assertThat(products.size()).isGreaterThanOrEqualTo(3);
    }

    @Test
    void testGetProductById() {
        ProductDTO product = productService.getProductById(1L);
        assertThat(product).isNotNull();
        assertThat(product.getId()).isEqualTo(1L);
        assertThat(product.getName()).isEqualTo("iPhone 15 Pro");
        assertThat(product.getPrice()).isEqualByComparingTo(new BigDecimal("8999.00"));
    }

    @Test
    void testGetProductByIdNotFound() {
        ProductDTO product = productService.getProductById(999L);
        assertThat(product).isNull();
    }

    @Test
    void testCreateProduct() {
        ProductDTO dto = new ProductDTO();
        dto.setName("Test Product");
        dto.setPrice(new BigDecimal("99.99"));
        dto.setStock(100);
        dto.setDescription("Test Description");
        dto.setCategory("Test Category");

        boolean result = productService.createProduct(dto);
        assertThat(result).isTrue();

        List<ProductDTO> products = productService.listProducts();
        ProductDTO saved = products.stream()
                .filter(p -> p.getName().equals("Test Product"))
                .findFirst()
                .orElse(null);
        assertThat(saved).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(1);
    }

    @Test
    void testUpdateProduct() {
        ProductDTO dto = productService.getProductById(1L);
        assertThat(dto).isNotNull();

        String originalName = dto.getName();
        dto.setName("Updated iPhone");
        dto.setPrice(new BigDecimal("7999.00"));

        boolean result = productService.updateProduct(dto);
        assertThat(result).isTrue();

        ProductDTO updated = productService.getProductById(1L);
        assertThat(updated.getName()).isEqualTo("Updated iPhone");
        assertThat(updated.getPrice()).isEqualByComparingTo(new BigDecimal("7999.00"));
    }

    @Test
    void testDeleteProduct() {
        ProductDTO dto = new ProductDTO();
        dto.setName("To Be Deleted");
        dto.setPrice(new BigDecimal("9.99"));
        dto.setStock(10);
        productService.createProduct(dto);

        List<ProductDTO> beforeDelete = productService.listProducts();
        ProductDTO toDelete = beforeDelete.stream()
                .filter(p -> p.getName().equals("To Be Deleted"))
                .findFirst()
                .orElse(null);
        assertThat(toDelete).isNotNull();
        Long id = toDelete.getId();

        boolean result = productService.deleteProduct(id);
        assertThat(result).isTrue();

        ProductDTO deleted = productService.getProductById(id);
        assertThat(deleted).isNull();
    }

    @Test
    void testReduceStockSuccess() {
        ProductDTO product = productService.getProductById(1L);
        assertThat(product).isNotNull();
        Integer originalStock = product.getStock();

        boolean result = productService.reduceStock(1L, 5);
        assertThat(result).isTrue();

        ProductDTO updated = productService.getProductById(1L);
        assertThat(updated.getStock()).isEqualTo(originalStock - 5);
    }

    @Test
    void testReduceStockInsufficient() {
        ProductDTO product = productService.getProductById(1L);
        assertThat(product).isNotNull();
        Integer originalStock = product.getStock();

        boolean result = productService.reduceStock(1L, originalStock + 100);
        assertThat(result).isFalse();

        ProductDTO unchanged = productService.getProductById(1L);
        assertThat(unchanged.getStock()).isEqualTo(originalStock);
    }

    @Test
    void testReduceStockProductNotFound() {
        boolean result = productService.reduceStock(999L, 1);
        assertThat(result).isFalse();
    }
}