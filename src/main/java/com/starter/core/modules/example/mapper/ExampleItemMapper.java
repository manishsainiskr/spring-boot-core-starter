package com.starter.core.modules.example.mapper;

import com.starter.core.modules.example.dto.request.CreateExampleItemRequest;
import com.starter.core.modules.example.dto.request.UpdateExampleItemRequest;
import com.starter.core.modules.example.dto.response.ExampleItemResponse;
import com.starter.core.modules.example.entity.ExampleItem;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface ExampleItemMapper {

    ExampleItem toEntity(CreateExampleItemRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntity(UpdateExampleItemRequest request, @MappingTarget ExampleItem entity);

    ExampleItemResponse toResponse(ExampleItem entity);
}
