package com.codewiththyrex.store.dto;

import com.codewiththyrex.store.entity.Size;

import java.util.Map;

public record ProductStockResponse(
        Long productId,
        Map<Size, Integer> stock
) {}