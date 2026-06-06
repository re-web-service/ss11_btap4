package com.bai3.ecommerce.service;

import com.bai3.ecommerce.exception.InsufficientStockException;
import com.bai3.ecommerce.model.CartItem;
import com.bai3.ecommerce.model.Product;
import com.bai3.ecommerce.model.ShoppingCart;
import com.bai3.ecommerce.repository.CartRepository;
import com.bai3.ecommerce.repository.ProductRepository;

import java.util.Optional;

public class ShoppingCartService {
    private final ProductRepository producctRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository producctRepository, CartRepository cartRepository) {
        this.producctRepository = producctRepository;
        this.cartRepository = cartRepository;
    }

    public ShoppingCart addProductToCart(Long userId, Long productId,int quantity){
        if(quantity<=0){
            throw new IllegalArgumentException("Quantity must be positive");
        }
        Product product = producctRepository.findById(productId);
        if(product==null){
            throw new IllegalArgumentException("Product not found");
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseGet(()->new ShoppingCart(userId));
        Optional<CartItem> existingItem = cart.findItemByProductId(productId);
        int currentQuantityInCart = existingItem.map(CartItem::getQuantity).orElse(0);
        int totaLRequestQuantity = currentQuantityInCart + quantity;

        if(product.getStock() < totaLRequestQuantity){
            throw new InsufficientStockException("Not enough stock for product: "+ product);
        }

        if (existingItem.isPresent()) {
            existingItem.get().setQuantity(totaLRequestQuantity);
        } else {
            cart.addItem(new CartItem(productId, quantity));
        }

        return cartRepository.save(cart);
    }

    public ShoppingCart updateProductQuantity(Long userId, Long productId, int newQuantity) {
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found for user: " + userId));

        CartItem itemToUpdate = cart.findItemByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found in cart: " + productId));

        Product product = producctRepository.findById(productId);
        if (product == null) {
            throw new IllegalArgumentException("Product not found in database: " + productId);
        }

        if (product.getStock() < newQuantity) {
            throw new InsufficientStockException("Not enough stock for product: " + product.getName());
        }

        itemToUpdate.setQuantity(newQuantity);
        return cartRepository.save(cart);
    }

    public ShoppingCart removeProductFromCart(Long userId, Long productId) {
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found for user: " + userId));

        CartItem itemToRemove = cart.findItemByProductId(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found in cart: " + productId));

        cart.removeItem(itemToRemove);
        return cartRepository.save(cart);
    }
}














