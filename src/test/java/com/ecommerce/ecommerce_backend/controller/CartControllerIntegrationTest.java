package com.ecommerce.ecommerce_backend.controller;

import com.ecommerce.ecommerce_backend.dto.AddItemToCartDTO;
import com.ecommerce.ecommerce_backend.dto.CartDTO;
import com.ecommerce.ecommerce_backend.dto.UpdateCartItemDTO;
import com.ecommerce.ecommerce_backend.model.Product;
import com.ecommerce.ecommerce_backend.repository.ProductRepository;
import com.ecommerce.ecommerce_backend.repository.CartRepository;
import com.ecommerce.ecommerce_backend.repository.CartItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.ecommerce.ecommerce_backend.dto.SignupRequest;
import com.ecommerce.ecommerce_backend.dto.LoginRequest;
import com.ecommerce.ecommerce_backend.dto.JwtResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.annotation.DirtiesContext;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)

class CartControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;


    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    private Product product;

    private String jwtToken;

    @BeforeEach
    void setUp() {
        // Clean up cart and cart item data to ensure test isolation
        cartItemRepository.deleteAll();
        cartRepository.deleteAll();

        product = new Product();
        product.setName("Test Product");
        product.setDescription("Test Description");
        product.setPrice(BigDecimal.TEN);
        product.setStock(10);
        product = productRepository.save(product);

        // Use a unique email for each test run
        String uniqueEmail = "testuser_" + System.currentTimeMillis() + "@example.com";
        String password = "password123";

        // Register user
        SignupRequest signupRequest = new SignupRequest();
        signupRequest.setEmail(uniqueEmail);
        signupRequest.setPassword(password);
        restTemplate.postForEntity("/api/auth/signup", signupRequest, String.class);

        // Prepare login request
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail(uniqueEmail);
        loginRequest.setPassword(password);

        // Ensure user is committed before login
        boolean userExists = false;
        int retries = 0;
        while (!userExists && retries < 10) {
            try {
                ResponseEntity<String> check = restTemplate.postForEntity("/api/auth/signin", loginRequest, String.class);
                if (check.getStatusCode().is2xxSuccessful()) {
                    userExists = true;
                } else {
                        try {
                            Thread.sleep(50);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }
                    retries++;
                }
            } catch (Exception e) {
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                retries++;
            }
        }

        // Login user
        ResponseEntity<JwtResponse> loginResponse = restTemplate.postForEntity("/api/auth/signin", loginRequest, JwtResponse.class);
        this.jwtToken = loginResponse.getBody() != null ? loginResponse.getBody().getToken() : null;
    }

    @Test
    void shouldAddItemToCartAndReturnCreated() {
        // Given
        AddItemToCartDTO addItemToCartDTO = new AddItemToCartDTO();
        addItemToCartDTO.setProductId(product.getId());
        addItemToCartDTO.setQuantity(2);

        // When
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<AddItemToCartDTO> request = new HttpEntity<>(addItemToCartDTO, headers);
        ResponseEntity<CartDTO> response = restTemplate.postForEntity("/api/cart/add", request, CartDTO.class);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getItems()).hasSize(1);
        assertThat(response.getBody().getItems().get(0).getProductId()).isEqualTo(product.getId());
        assertThat(response.getBody().getItems().get(0).getQuantity()).isEqualTo(2);
    }

    @Test
    void shouldGetCartWithItems() {
        // Given
        AddItemToCartDTO addItemToCartDTO = new AddItemToCartDTO();
        addItemToCartDTO.setProductId(product.getId());
        addItemToCartDTO.setQuantity(2);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<AddItemToCartDTO> request = new HttpEntity<>(addItemToCartDTO, headers);
        restTemplate.postForEntity("/api/cart/add", request, CartDTO.class);

        // When
        HttpEntity<Void> getRequest = new HttpEntity<>(headers);
        ResponseEntity<CartDTO> response = restTemplate.exchange("/api/cart", HttpMethod.GET, getRequest, CartDTO.class);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getItems()).hasSize(1);
    }
    
    @Test
    void shouldReturnEmptyCartWhenNoItemsAdded() {
        // When
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);
        ResponseEntity<CartDTO> response = restTemplate.exchange("/api/cart", HttpMethod.GET, request, CartDTO.class);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getItems()).isEmpty();
    }

    @Test
    void shouldReturnErrorWhenAddingItemWithInsufficientStock() {
        // Given
        AddItemToCartDTO addItemToCartDTO = new AddItemToCartDTO();
        addItemToCartDTO.setProductId(product.getId());
        addItemToCartDTO.setQuantity(11);

        // When
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<AddItemToCartDTO> request = new HttpEntity<>(addItemToCartDTO, headers);
        ResponseEntity<String> response = restTemplate.postForEntity("/api/cart/add", request, String.class);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void shouldReturnNotFoundWhenAddingNonExistentProduct() {
        // Given
        AddItemToCartDTO addItemToCartDTO = new AddItemToCartDTO();
        addItemToCartDTO.setProductId(999L);
        addItemToCartDTO.setQuantity(1);

        // When
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<AddItemToCartDTO> request = new HttpEntity<>(addItemToCartDTO, headers);
        ResponseEntity<String> response = restTemplate.postForEntity("/api/cart/add", request, String.class);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
    
    @Test
    void shouldUpdateCartItemQuantity() {
        // Given
        // First add an item to the cart
        AddItemToCartDTO addItemToCartDTO = new AddItemToCartDTO();
        addItemToCartDTO.setProductId(product.getId());
        addItemToCartDTO.setQuantity(1);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<AddItemToCartDTO> addRequest = new HttpEntity<>(addItemToCartDTO, headers);
        ResponseEntity<CartDTO> addResponse = restTemplate.postForEntity("/api/cart/add", addRequest, CartDTO.class);
        Long cartItemId = addResponse.getBody().getItems().get(0).getId();

        // Then update the quantity
        UpdateCartItemDTO updateCartItemDTO = new UpdateCartItemDTO();
        updateCartItemDTO.setQuantity(3);
        HttpEntity<UpdateCartItemDTO> updateRequest = new HttpEntity<>(updateCartItemDTO, headers);

        // When
        ResponseEntity<CartDTO> response = restTemplate.exchange(
                "/api/cart/item/" + cartItemId,
                HttpMethod.PUT,
                updateRequest,
                CartDTO.class);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getItems()).hasSize(1);
        assertThat(response.getBody().getItems().get(0).getQuantity()).isEqualTo(3);
    }

    @Test
    void shouldRemoveCartItem() {
        // Given
        // First add an item to the cart
        AddItemToCartDTO addItemToCartDTO = new AddItemToCartDTO();
        addItemToCartDTO.setProductId(product.getId());
        addItemToCartDTO.setQuantity(1);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<AddItemToCartDTO> addRequest = new HttpEntity<>(addItemToCartDTO, headers);
        ResponseEntity<CartDTO> addResponse = restTemplate.postForEntity("/api/cart/add", addRequest, CartDTO.class);
        Long cartItemId = addResponse.getBody().getItems().get(0).getId();

        // When
        ResponseEntity<CartDTO> response = restTemplate.exchange(
                "/api/cart/item/" + cartItemId,
                HttpMethod.DELETE,
                new HttpEntity<>(headers),
                CartDTO.class);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getItems()).isEmpty();
    }

    @Test
    void shouldReturnErrorWhenUpdatingNonexistentCartItem() {
    // Given
    // Use the token from setUp (unique user)
    String token = jwtToken;
    System.out.println("JWT token used in test: " + token);

    // Add an item to the cart to ensure the user has a cart
    AddItemToCartDTO addItemToCartDTO = new AddItemToCartDTO();
    addItemToCartDTO.setProductId(product.getId());
    addItemToCartDTO.setQuantity(1);
    HttpHeaders addHeaders = new HttpHeaders();
    addHeaders.setBearerAuth(token);
    HttpEntity<AddItemToCartDTO> addRequest = new HttpEntity<>(addItemToCartDTO, addHeaders);
    restTemplate.postForEntity("/api/cart/add", addRequest, CartDTO.class);

    // Now try to update a non-existent cart item
    UpdateCartItemDTO updateCartItemDTO = new UpdateCartItemDTO();
    updateCartItemDTO.setQuantity(3);
    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(token);
    HttpEntity<UpdateCartItemDTO> updateRequest = new HttpEntity<>(updateCartItemDTO, headers);

    // When
    ResponseEntity<Map<String, String>> response = restTemplate.exchange(
        "/api/cart/item/999",
        HttpMethod.PUT,
        updateRequest,
        new ParameterizedTypeReference<Map<String, String>>() {});

    // Then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(response.getBody()).containsKey("message");
    assertThat(response.getBody().get("message")).isEqualTo("Cart item not found");
    }

    @Test
    void shouldIsolateCartsBetweenDifferentSessions() {
        // Given
        // Session 1 adds an item
        AddItemToCartDTO addItemToCartDTO1 = new AddItemToCartDTO();
        addItemToCartDTO1.setProductId(product.getId());
        addItemToCartDTO1.setQuantity(1);
        HttpHeaders headers1 = new HttpHeaders();
        headers1.setBearerAuth(jwtToken);
        HttpEntity<AddItemToCartDTO> request1 = new HttpEntity<>(addItemToCartDTO1, headers1);
        restTemplate.postForEntity("/api/cart/add", request1, CartDTO.class);

        // Session 2 adds a different quantity
        TestRestTemplate restTemplate2 = new TestRestTemplate();
        AddItemToCartDTO addItemToCartDTO2 = new AddItemToCartDTO();
        addItemToCartDTO2.setProductId(product.getId());
        addItemToCartDTO2.setQuantity(5);
        HttpHeaders headers2 = new HttpHeaders();
        // No cookies for session 2, so it's a new session
        HttpEntity<AddItemToCartDTO> request2 = new HttpEntity<>(addItemToCartDTO2, headers2);
        restTemplate2.postForEntity("http://localhost:" + port + "/api/cart/add", request2, CartDTO.class);
        
        // When
        // Get cart for session 1
        HttpEntity<Void> getRequest1 = new HttpEntity<>(headers1);
        ResponseEntity<CartDTO> cartResponse1 = restTemplate.exchange("/api/cart", HttpMethod.GET, getRequest1, CartDTO.class);

        // Then
        assertThat(cartResponse1.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(cartResponse1.getBody()).isNotNull();
        assertThat(cartResponse1.getBody().getItems()).hasSize(1);
        assertThat(cartResponse1.getBody().getItems().get(0).getQuantity()).isEqualTo(1);
    }
}