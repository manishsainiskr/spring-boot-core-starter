package com.starter.core.modules.settings.repository;

import com.starter.core.modules.settings.entity.AppSetting;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AppSettingRepository extends MongoRepository<AppSetting, String> {
    Optional<AppSetting> findByKey(String key);

    List<AppSetting> findByIsPublicTrue();
}
