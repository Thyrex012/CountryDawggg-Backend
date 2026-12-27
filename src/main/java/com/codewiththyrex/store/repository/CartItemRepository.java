package com.codewiththyrex.store.repository;

import com.codewiththyrex.store.entity.CartItem;
import com.codewiththyrex.store.entity.Product;
import com.codewiththyrex.store.entity.Size;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    // Retrieve all items belonging to a cart
    List<CartItem> findByCartId(Long cartId);

    void deleteByCartIdAndProductIdAndSize(Long cartId, Long productId, Size size);

    // Remove all items belonging to a cart
    void deleteByCartId(Long cartId);
}
