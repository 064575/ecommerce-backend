package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.dto.CartDTO;
import com.ecommerce.ecommerce_backend.dto.UpdateCartItemDTO;
import com.ecommerce.ecommerce_backend.exception.CartItemNotFoundException;
import com.ecommerce.ecommerce_backend.exception.InsufficientStockException;
import com.ecommerce.ecommerce_backend.model.Cart;
import com.ecommerce.ecommerce_backend.model.CartItem;
import com.ecommerce.ecommerce_backend.model.Product;
import com.ecommerce.ecommerce_backend.model.User;
import com.ecommerce.ecommerce_backend.repository.CartItemRepository;
import com.ecommerce.ecommerce_backend.repository.CartRepository;
import com.ecommerce.ecommerce_backend.repository.ProductRepository;
import com.ecommerce.ecommerce_backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CartService cartService;

    private Product product;
    private Cart cart;
    private User user;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(1L);
        product.setName("Test Product");
        product.setPrice(BigDecimal.TEN);
        product.setStock(10);

        user = new User();
        user.setId(1L);

        cart = new Cart();
        cart.setId(1L);
        cart.setUser(user);
    }

    @Test
    void shouldAddItemToNewCart() {
        // Given
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        CartDTO result = cartService.addItemToCart(1L, 1L, 2);

        // Then
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getProductId()).isEqualTo(1L);
        assertThat(result.getItems().get(0).getQuantity()).isEqualTo(2);
    }

    @Test
    void shouldAddItemToExistingCart() {
        // Given
        CartItem existingItem = new CartItem();
        existingItem.setProduct(product);
        existingItem.setQuantity(1);
        cart.addItem(existingItem);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        CartDTO result = cartService.addItemToCart(1L, 1L, 2);

        // Then
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getQuantity()).isEqualTo(3);
    }

    @Test
    void shouldThrowExceptionWhenStockIsInsufficient() {
        // Given
        product.setStock(1);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        // When & Then
        assertThrows(InsufficientStockException.class, () -> {
            cartService.addItemToCart(1L, 1L, 2);
        });
    }

    @Test
    void shouldUpdateCartItemQuantity() {
        // Given
        CartItem existingItem = new CartItem();
        existingItem.setId(1L);
        existingItem.setProduct(product);
        existingItem.setQuantity(1);
        existingItem.setCart(cart);
        cart.addItem(existingItem);

        UpdateCartItemDTO updateDTO = new UpdateCartItemDTO();
        updateDTO.setQuantity(2);

        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        CartDTO result = cartService.updateCartItemQuantity(1L, 1L, updateDTO);

        // Then
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getQuantity()).isEqualTo(2);
    }

    @Test
    void shouldThrowCartItemNotFoundWhenUpdatingNonexistentItem() {
        // Given
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        UpdateCartItemDTO updateDTO = new UpdateCartItemDTO();
        updateDTO.setQuantity(2);

        // When & Then
        assertThrows(CartItemNotFoundException.class, () -> {
            cartService.updateCartItemQuantity(1L, 999L, updateDTO);
        });
    }

    @Test
    void shouldRemoveCartItem() {
        // Given
        CartItem existingItem = new CartItem();
        existingItem.setId(1L);
        existingItem.setProduct(product);
        existingItem.setQuantity(1);
        existingItem.setCart(cart);
        cart.addItem(existingItem);

        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        // When
        CartDTO result = cartService.removeCartItem(1L, 1L);

        // Then
        assertThat(result.getItems()).isEmpty();
    }

    @Test
    void shouldThrowCartItemNotFoundWhenRemovingNonexistentItem() {
        // Given
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        // When & Then
        assertThrows(CartItemNotFoundException.class, () -> {
            cartService.removeCartItem(1L, 999L);
        });
    }
}