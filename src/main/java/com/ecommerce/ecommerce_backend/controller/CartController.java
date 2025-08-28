package com.ecommerce.ecommerce_backend.controller;

import com.ecommerce.ecommerce_backend.dto.AddItemToCartDTO;
import com.ecommerce.ecommerce_backend.dto.CartDTO;
import com.ecommerce.ecommerce_backend.dto.UpdateCartItemDTO;
import com.ecommerce.ecommerce_backend.service.CartService;
import com.ecommerce.ecommerce_backend.repository.UserRepository;
import com.ecommerce.ecommerce_backend.model.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")

@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<CartDTO> getCart(@AuthenticationPrincipal UserDetails userDetails) {
        String email = userDetails.getUsername();
        User user = userRepository.findByEmail(email).orElseThrow();
        Long userId = user.getId();
        CartDTO cart = cartService.getCartByUserId(userId);
        return ResponseEntity.ok(cart);
    }

    @PostMapping("/add")
    public ResponseEntity<CartDTO> addItemToCart(@Valid @RequestBody AddItemToCartDTO addItemToCartDTO, @AuthenticationPrincipal UserDetails userDetails) {
        String email = userDetails.getUsername();
        User user = userRepository.findByEmail(email).orElseThrow();
        Long userId = user.getId();
        CartDTO cart = cartService.addItemToCart(userId, addItemToCartDTO.getProductId(), addItemToCartDTO.getQuantity());
        return ResponseEntity.ok(cart);
    }

    @PutMapping("/item/{id}")
    public ResponseEntity<CartDTO> updateCartItemQuantity(
            @PathVariable("id") Long cartItemId,
            @Valid @RequestBody UpdateCartItemDTO updateCartItemDTO,
            @AuthenticationPrincipal UserDetails userDetails) {
        String email = userDetails.getUsername();
        User user = userRepository.findByEmail(email).orElseThrow();
        Long userId = user.getId();
        CartDTO cart = cartService.updateCartItemQuantity(userId, cartItemId, updateCartItemDTO);
        return ResponseEntity.ok(cart);
    }

    @DeleteMapping("/item/{id}")
    public ResponseEntity<CartDTO> removeCartItem(
            @PathVariable("id") Long cartItemId,
            @AuthenticationPrincipal UserDetails userDetails) {
        String email = userDetails.getUsername();
        User user = userRepository.findByEmail(email).orElseThrow();
        Long userId = user.getId();
        CartDTO cart = cartService.removeCartItem(userId, cartItemId);
        return ResponseEntity.ok(cart);
    }
}