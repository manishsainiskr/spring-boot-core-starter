package com.starter.core.modules.settings.service;

import com.starter.core.modules.settings.dto.request.UpsertSettingRequest;
import com.starter.core.modules.settings.dto.response.SettingResponse;
import com.starter.core.modules.settings.entity.AppSetting;
import com.starter.core.modules.settings.repository.AppSettingRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SettingsService {

    private final AppSettingRepository settingRepository;

    public List<SettingResponse> listPublicSettings() {
        return settingRepository.findByIsPublicTrue().stream().map(this::toResponse).toList();
    }

    public List<SettingResponse> listAllSettings() {
        return settingRepository.findAll().stream().map(this::toResponse).toList();
    }

    public SettingResponse upsert(String key, UpsertSettingRequest request) {
        String normalizedKey = key.trim();
        AppSetting setting =
                settingRepository
                        .findByKey(normalizedKey)
                        .orElseGet(
                                () -> {
                                    AppSetting s = new AppSetting();
                                    s.setKey(normalizedKey);
                                    return s;
                                });
        setting.setValue(request.value());
        setting.setDescription(request.description());
        setting.setPublic(request.isPublic());
        return toResponse(settingRepository.save(setting));
    }

    private SettingResponse toResponse(AppSetting setting) {
        return new SettingResponse(
                setting.getId(),
                setting.getKey(),
                setting.getValue(),
                setting.getDescription(),
                setting.isPublic(),
                setting.getUpdatedAt());
    }
}
