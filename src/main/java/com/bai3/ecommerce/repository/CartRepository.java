package com.bai3.ecommerce.repository;

import com.bai3.ecommerce.model.ShoppingCart;

import java.util.Optional;

public interface CartRepository {
    Optional<ShoppingCart> findByUserId(Long userId);
    ShoppingCart save(ShoppingCart cart);
}

