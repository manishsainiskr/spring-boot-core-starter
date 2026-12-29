package com.starter.core.modules.settings.controller;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.modules.settings.dto.request.UpsertSettingRequest;
import com.starter.core.modules.settings.dto.response.SettingResponse;
import com.starter.core.modules.settings.service.SettingsService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiConstants.ROUTE_SETTINGS)
@RequiredArgsConstructor
public class SettingsController {

    private final SettingsService settingsService;

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<List<SettingResponse>>> listPublic() {
        return ResponseEntity.ok(ApiResponse.ok(settingsService.listPublicSettings()));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('settings.manage')")
    public ResponseEntity<ApiResponse<List<SettingResponse>>> listAll() {
        return ResponseEntity.ok(ApiResponse.ok(settingsService.listAllSettings()));
    }

    @PutMapping("/{key}")
    @PreAuthorize("hasAuthority('settings.manage')")
    public ResponseEntity<ApiResponse<SettingResponse>> upsert(
            @PathVariable String key, @Valid @RequestBody UpsertSettingRequest request) {
        return ResponseEntity.ok(
                ApiResponse.ok(settingsService.upsert(key, request), "Setting saved"));
    }
}
