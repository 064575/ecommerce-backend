package com.ecommerce.ecommerce_backend.controller;

import com.ecommerce.ecommerce_backend.dto.CreateProductDTO;
import com.ecommerce.ecommerce_backend.dto.ProductDTO;
import com.ecommerce.ecommerce_backend.repository.CartItemRepository;
import com.ecommerce.ecommerce_backend.repository.CartRepository;
import com.ecommerce.ecommerce_backend.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.ecommerce.ecommerce_backend.TestConfig;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import com.ecommerce.ecommerce_backend.dto.RestResponsePage;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import com.ecommerce.ecommerce_backend.dto.SignupRequest;
import com.ecommerce.ecommerce_backend.dto.LoginRequest;
import com.ecommerce.ecommerce_backend.dto.JwtResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpEntity;

import com.ecommerce.ecommerce_backend.model.Role;

import com.ecommerce.ecommerce_backend.repository.UserRepository;

import java.math.BigDecimal;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestConfig.class)
class ProductControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private UserRepository userRepository;

    private String baseUrl;

    private String adminJwtToken;

    @BeforeEach
    void setUp() {
        baseUrl = "http://localhost:" + port + "/api/products";
        cartItemRepository.deleteAll();
        cartRepository.deleteAll();
        productRepository.deleteAll(); // Clear the database before each test

        // Register and login an admin user to get JWT token
        SignupRequest signupRequest = new SignupRequest();
        signupRequest.setEmail("admin@example.com");
        signupRequest.setPassword("adminpass");
        try {
            restTemplate.postForEntity("/api/auth/signup", signupRequest, String.class);
        } catch (Exception ignored) {
            // Ignore error if user already exists
        }

        // Set admin role in DB (since signup defaults to USER)
        userRepository.findByEmail("admin@example.com").ifPresent(u -> {
            u.setRole(Role.ADMIN);
            userRepository.save(u);
            userRepository.flush();
        });

        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("admin@example.com");
        loginRequest.setPassword("adminpass");
        ResponseEntity<JwtResponse> loginResponse = restTemplate.postForEntity("/api/auth/signin", loginRequest, JwtResponse.class);
        this.adminJwtToken = loginResponse.getBody() != null ? loginResponse.getBody().getToken() : null;
    }

    @Test
    void shouldCreateProduct() {
        CreateProductDTO createProductDTO = new CreateProductDTO();
        createProductDTO.setName("New Product");
        createProductDTO.setDescription("New product description");
        createProductDTO.setPrice(BigDecimal.valueOf(250.00));
        createProductDTO.setStock(50);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminJwtToken);
        HttpEntity<CreateProductDTO> request = new HttpEntity<>(createProductDTO, headers);
        ResponseEntity<ProductDTO> response = restTemplate.postForEntity(baseUrl, request, ProductDTO.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(Objects.requireNonNull(response.getBody()).getName()).isEqualTo("New Product");
        assertThat(productRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldGetAllProducts() {
        // Create a product first
        CreateProductDTO createProductDTO = new CreateProductDTO();
        createProductDTO.setName("Test Product");
        createProductDTO.setDescription("Description");
        createProductDTO.setPrice(BigDecimal.TEN);
        createProductDTO.setStock(10);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminJwtToken);
        HttpEntity<CreateProductDTO> createRequest = new HttpEntity<>(createProductDTO, headers);
        restTemplate.postForEntity(baseUrl, createRequest, ProductDTO.class);

        // GET is public, so no auth header needed
        HttpEntity<Void> getRequest = new HttpEntity<>(null);
        ResponseEntity<RestResponsePage<ProductDTO>> response = restTemplate.exchange(
                baseUrl, HttpMethod.GET, getRequest, new ParameterizedTypeReference<RestResponsePage<ProductDTO>>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Objects.requireNonNull(response.getBody()).getTotalElements()).isEqualTo(1);
        assertThat(response.getBody().getContent().get(0).getName()).isEqualTo("Test Product");
    }

    @Test
    void shouldGetProductById() {
        // Create a product first
        CreateProductDTO createProductDTO = new CreateProductDTO();
        createProductDTO.setName("Test Product");
        createProductDTO.setDescription("Description");
        createProductDTO.setPrice(BigDecimal.TEN);
        createProductDTO.setStock(10);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminJwtToken);
        HttpEntity<CreateProductDTO> createRequest = new HttpEntity<>(createProductDTO, headers);
        ResponseEntity<ProductDTO> createResponse = restTemplate.postForEntity(baseUrl, createRequest, ProductDTO.class);
        Long productId = Objects.requireNonNull(createResponse.getBody()).getId();

        // GET is public, so no auth header needed
        HttpEntity<Void> getRequest = new HttpEntity<>(null);
        ResponseEntity<ProductDTO> response = restTemplate.exchange(baseUrl + "/" + productId, HttpMethod.GET, getRequest, ProductDTO.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(Objects.requireNonNull(response.getBody()).getId()).isEqualTo(productId);
        assertThat(response.getBody().getName()).isEqualTo("Test Product");
    }

    @Test
    void shouldReturnNotFoundForNonExistentProduct() {
        // GET is public, so no auth header needed
        HttpEntity<Void> getRequest = new HttpEntity<>(null);
        ResponseEntity<String> response = restTemplate.exchange(baseUrl + "/999", HttpMethod.GET, getRequest, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}