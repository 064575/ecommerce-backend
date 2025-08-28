package com.ecommerce.ecommerce_backend.repository;

import com.ecommerce.ecommerce_backend.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class ProductRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void shouldFindProductsByNameContainingIgnoreCase() {
        // Given
        Product product1 = new Product();
        product1.setName("Laptop");
        product1.setDescription("Powerful laptop");
        product1.setPrice(BigDecimal.valueOf(1200.00));
        product1.setStock(10);
        product1.setCreatedAt(LocalDateTime.now());
        entityManager.persist(product1);

        Product product2 = new Product();
        product2.setName("Gaming PC");
        product2.setDescription("High-end gaming machine");
        product2.setPrice(BigDecimal.valueOf(2500.00));
        product2.setStock(5);
        product2.setCreatedAt(LocalDateTime.now());
        entityManager.persist(product2);

        entityManager.flush();

        // When
        Page<Product> foundProducts = productRepository.findByNameContainingIgnoreCase("laptop", PageRequest.of(0, 10));

        // Then
        assertThat(foundProducts).isNotNull();
        assertThat(foundProducts.getTotalElements()).isEqualTo(1);
        assertThat(foundProducts.getContent().get(0).getName()).isEqualTo("Laptop");
    }

    @Test
    void shouldFindProductsByPriceBetween() {
        // Given
        Product product1 = new Product();
        product1.setName("Product A");
        product1.setDescription("Desc A");
        product1.setPrice(BigDecimal.valueOf(50.00));
        product1.setStock(10);
        product1.setCreatedAt(LocalDateTime.now());
        entityManager.persist(product1);

        Product product2 = new Product();
        product2.setName("Product B");
        product2.setDescription("Desc B");
        product2.setPrice(BigDecimal.valueOf(150.00));
        product2.setStock(5);
        product2.setCreatedAt(LocalDateTime.now());
        entityManager.persist(product2);

        Product product3 = new Product();
        product3.setName("Product C");
        product3.setDescription("Desc C");
        product3.setPrice(BigDecimal.valueOf(250.00));
        product3.setStock(20);
        product3.setCreatedAt(LocalDateTime.now());
        entityManager.persist(product3);

        entityManager.flush();

        // When
        List<Product> foundProducts = productRepository.findByPriceBetween(BigDecimal.valueOf(10.00), BigDecimal.valueOf(200.00));

        // Then
        assertThat(foundProducts).hasSize(2);
        assertThat(foundProducts).extracting(Product::getName).containsExactlyInAnyOrder("Product A", "Product B");
    }

    @Test
    void shouldFindProductsByStockGreaterThan() {
        // Given
        Product product1 = new Product();
        product1.setName("Product X");
        product1.setDescription("Desc X");
        product1.setPrice(BigDecimal.valueOf(10.00));
        product1.setStock(5);
        product1.setCreatedAt(LocalDateTime.now());
        entityManager.persist(product1);

        Product product2 = new Product();
        product2.setName("Product Y");
        product2.setDescription("Desc Y");
        product2.setPrice(BigDecimal.valueOf(20.00));
        product2.setStock(15);
        product2.setCreatedAt(LocalDateTime.now());
        entityManager.persist(product2);

        entityManager.flush();

        // When
        List<Product> foundProducts = productRepository.findByStockGreaterThan(10);

        // Then
        assertThat(foundProducts).hasSize(1);
        assertThat(foundProducts.get(0).getName()).isEqualTo("Product Y");
    }
}