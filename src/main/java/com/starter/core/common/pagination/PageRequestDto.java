package com.starter.core.common.pagination;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Getter
@Setter
public class PageRequestDto {

    @Min(0)
    private int page = 0;

    @Min(1)
    @Max(100)
    private int size = 20;

    private String sortBy = "createdAt";
    private String sortDir = "desc";

    public Pageable toPageable(int maxPageSize, java.util.Set<String> allowedSortFields) {
        int safeSize = Math.min(Math.max(1, size), maxPageSize);
        String safeSortField =
                allowedSortFields != null && allowedSortFields.contains(sortBy)
                        ? sortBy
                        : "createdAt";
        Sort.Direction direction =
                "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(Math.max(0, page), safeSize, Sort.by(direction, safeSortField));
    }
}
