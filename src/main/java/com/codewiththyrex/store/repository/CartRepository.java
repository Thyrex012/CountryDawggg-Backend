package com.codewiththyrex.store.repository;

import com.codewiththyrex.store.entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {

    // Find a cart belonging to a particular user
    Optional<Cart> findByUserId(Long userId);
}
