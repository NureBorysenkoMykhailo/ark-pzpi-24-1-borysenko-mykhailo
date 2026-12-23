package ua.nure.geopass.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ua.nure.geopass.domain.SystemSetting;

public interface SystemSettingRepository extends JpaRepository<SystemSetting, String> { }

