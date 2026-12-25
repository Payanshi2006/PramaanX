package com.aicte.smartverify.common.dto;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

public record ActivityPage<T>(List<T> content, int page, int size, long totalElements, boolean hasNext) {
    public static PageRequest request(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new IllegalArgumentException("page must be non-negative and size must be 1-100");
        return PageRequest.of(page, size);
    }
    public static <T> ActivityPage<T> from(Page<T> result) {
        return new ActivityPage<>(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements(), result.hasNext());
    }
}
