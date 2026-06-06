package com.bai3.ecommerce.repository;

import com.bai3.ecommerce.model.Product;

public interface ProductRepository {
    Product findById(Long id);
    void save(Product prooduct);
}
