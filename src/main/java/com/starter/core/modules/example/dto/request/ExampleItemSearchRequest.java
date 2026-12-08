package com.starter.core.modules.example.dto.request;

import com.starter.core.common.pagination.PageRequestDto;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ExampleItemSearchRequest extends PageRequestDto {
    private String search;
    private String category;
    private Boolean active;
}
