package com.starter.core.modules.user.dto.request;

import com.starter.core.common.pagination.PageRequestDto;
import com.starter.core.modules.user.enums.UserStatus;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserSearchRequest extends PageRequestDto {
    private String search;
    private UserStatus status;
}
