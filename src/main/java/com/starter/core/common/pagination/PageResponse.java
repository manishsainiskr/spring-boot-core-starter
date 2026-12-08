package com.starter.core.common.pagination;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Spring Data Page-compatible DTO matching both nextjs-core-starter and react-admin-starter
 * SpringPageShape adapters (content, number [0-based], size, totalElements, totalPages, first,
 * last).
 */
public record PageResponse<T>(
        List<T> content,
        int number,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast());
    }
}
