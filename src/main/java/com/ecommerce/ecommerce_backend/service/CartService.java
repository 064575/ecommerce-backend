package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.dto.CartDTO;
import com.ecommerce.ecommerce_backend.dto.CartItemDTO;
import com.ecommerce.ecommerce_backend.dto.UpdateCartItemDTO;
import com.ecommerce.ecommerce_backend.exception.CartItemNotFoundException;
import com.ecommerce.ecommerce_backend.exception.InsufficientStockException;
import com.ecommerce.ecommerce_backend.exception.ProductNotFoundException;
import com.ecommerce.ecommerce_backend.exception.UnauthorizedCartAccessException;
import com.ecommerce.ecommerce_backend.model.Cart;
import com.ecommerce.ecommerce_backend.model.CartItem;
import com.ecommerce.ecommerce_backend.model.Product;
import com.ecommerce.ecommerce_backend.model.User;
import com.ecommerce.ecommerce_backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartDTO getCartByUserId(Long userId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> createNewCartForUser(userId));
        return convertToDTO(cart);
    }

    public CartDTO addItemToCart(Long userId, Long productId, Integer quantity) {
        // Find or create cart
        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> createNewCartForUser(userId));

        // Find product
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        // Check stock
        if (product.getStock() < quantity) {
            throw new InsufficientStockException("Not enough stock available");
        }

        // Find existing cart item or create new
        CartItem cartItem = cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(productId))
                .findFirst()
                .map(item -> {
                    item.setQuantity(item.getQuantity() + quantity);
                    return item;
                })
                .orElseGet(() -> {
                    CartItem newItem = new CartItem();
                    newItem.setProduct(product);
                    newItem.setQuantity(quantity);
                    cart.addItem(newItem);
                    return newItem;
                });

        cartItemRepository.save(cartItem);
        Cart updatedCart = cartRepository.save(cart);

        return convertToDTO(updatedCart);
    }

    private Cart createNewCartForUser(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        Cart cart = new Cart();
        cart.setUser(user);
        return cartRepository.save(cart);
    }

    private CartDTO convertToDTO(Cart cart) {
        CartDTO cartDTO = new CartDTO();
        cartDTO.setId(cart.getId());
        cartDTO.setItems(cart.getItems().stream().map(this::convertCartItemToDTO).collect(Collectors.toList()));
        cartDTO.setTotal(cart.getItems().stream()
                .map(item -> item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return cartDTO;
    }

    private CartItemDTO convertCartItemToDTO(CartItem cartItem) {
        CartItemDTO cartItemDTO = new CartItemDTO();
        cartItemDTO.setId(cartItem.getId());
        cartItemDTO.setProductId(cartItem.getProduct().getId());
        cartItemDTO.setProductName(cartItem.getProduct().getName());
        cartItemDTO.setPrice(cartItem.getProduct().getPrice());
        cartItemDTO.setQuantity(cartItem.getQuantity());
        return cartItemDTO;
    }

    public CartDTO updateCartItemQuantity(Long userId, Long cartItemId, UpdateCartItemDTO updateCartItemDTO) {
        // Find cart
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new CartItemNotFoundException("Cart not found"));

        // Find cart item
        CartItem cartItem = cart.getItems().stream()
                .filter(item -> item.getId().equals(cartItemId))
                .findFirst()
                .orElseThrow(() -> new CartItemNotFoundException("Cart item not found"));

        // Verify cart item belongs to user's cart
        if (!cartItem.getCart().getId().equals(cart.getId())) {
            throw new UnauthorizedCartAccessException("Unauthorized access to cart item");
        }

        // Check stock
        if (cartItem.getProduct().getStock() < updateCartItemDTO.getQuantity()) {
            throw new InsufficientStockException("Not enough stock available");
        }

        // Update quantity
        cartItem.setQuantity(updateCartItemDTO.getQuantity());
        cartItemRepository.save(cartItem);
        Cart updatedCart = cartRepository.save(cart);

        return convertToDTO(updatedCart);
    }

    public CartDTO removeCartItem(Long userId, Long cartItemId) {
        // Find cart
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new CartItemNotFoundException("Cart not found"));

        // Find cart item
        CartItem cartItem = cart.getItems().stream()
                .filter(item -> item.getId().equals(cartItemId))
                .findFirst()
                .orElseThrow(() -> new CartItemNotFoundException("Cart item not found"));

        // Verify cart item belongs to user's cart
        if (!cartItem.getCart().getId().equals(cart.getId())) {
            throw new UnauthorizedCartAccessException("Unauthorized access to cart item");
        }

        // Remove item
        cart.removeItem(cartItem);
        cartItemRepository.delete(cartItem);
        Cart updatedCart = cartRepository.save(cart);

        return convertToDTO(updatedCart);
    }
}