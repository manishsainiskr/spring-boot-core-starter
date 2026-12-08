package com.starter.core.modules.example.service;

import com.starter.core.common.exception.ResourceNotFoundException;
import com.starter.core.common.pagination.PageResponse;
import com.starter.core.config.AppProperties;
import com.starter.core.modules.audit.annotation.Auditable;
import com.starter.core.modules.example.dto.request.CreateExampleItemRequest;
import com.starter.core.modules.example.dto.request.ExampleItemSearchRequest;
import com.starter.core.modules.example.dto.request.UpdateExampleItemRequest;
import com.starter.core.modules.example.dto.response.ExampleItemResponse;
import com.starter.core.modules.example.entity.ExampleItem;
import com.starter.core.modules.example.mapper.ExampleItemMapper;
import com.starter.core.modules.example.repository.ExampleItemRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.features",
        name = "example-module",
        havingValue = "true",
        matchIfMissing = true)
public class ExampleItemService {

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("createdAt", "updatedAt", "name", "category", "active");

    private final ExampleItemRepository repository;
    private final ExampleItemMapper mapper;
    private final MongoTemplate mongoTemplate;
    private final AppProperties appProperties;

    public PageResponse<ExampleItemResponse> search(ExampleItemSearchRequest request) {
        Pageable pageable =
                request.toPageable(
                        appProperties.getPagination().getMaxPageSize(), ALLOWED_SORT_FIELDS);
        Criteria criteria = Criteria.where("deleted").is(false);
        if (StringUtils.hasText(request.getCategory())) {
            criteria = criteria.and("category").is(request.getCategory().trim());
        }
        if (request.getActive() != null) {
            criteria = criteria.and("active").is(request.getActive());
        }
        if (StringUtils.hasText(request.getSearch())) {
            String escaped = Pattern.quote(request.getSearch().trim());
            criteria = criteria.and("name").regex(escaped, "i");
        }

        Query query = Query.query(criteria).with(pageable);
        List<ExampleItem> items = mongoTemplate.find(query, ExampleItem.class);
        long total = mongoTemplate.count(Query.query(criteria), ExampleItem.class);
        return PageResponse.from(
                new PageImpl<>(items.stream().map(mapper::toResponse).toList(), pageable, total));
    }

    public ExampleItemResponse getById(String id) {
        return mapper.toResponse(findActive(id));
    }

    @Auditable(action = "EXAMPLE_ITEM_CREATED", resourceType = "ExampleItem")
    public ExampleItemResponse create(CreateExampleItemRequest request) {
        ExampleItem item = mapper.toEntity(request);
        item.setActive(true);
        return mapper.toResponse(repository.save(item));
    }

    @Auditable(action = "EXAMPLE_ITEM_UPDATED", resourceType = "ExampleItem")
    public ExampleItemResponse update(String id, UpdateExampleItemRequest request) {
        ExampleItem item = findActive(id);
        mapper.updateEntity(request, item);
        return mapper.toResponse(repository.save(item));
    }

    @Auditable(action = "EXAMPLE_ITEM_DELETED", resourceType = "ExampleItem")
    public void softDelete(String id, String actorId) {
        ExampleItem item = findActive(id);
        item.setDeleted(true);
        item.setDeletedAt(Instant.now());
        item.setDeletedBy(actorId);
        repository.save(item);
    }

    private ExampleItem findActive(String id) {
        return repository
                .findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("ExampleItem", id));
    }
}
