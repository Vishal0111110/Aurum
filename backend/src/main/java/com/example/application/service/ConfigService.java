package com.example.application.service;

import com.example.api.dto.*;
import com.example.application.util.JsonMapper;
import com.example.domain.entity.*;
import com.example.domain.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConfigService {

    private final SystemConfigRepository systemConfigRepository;
    private final AgentConfigRepository agentConfigRepository;
    private final DataSourceConfigRepository dataSourceConfigRepository;
    private final UserPreferenceRepository userPreferenceRepository;

    @Transactional(readOnly = true)
    public SystemConfigDTO getSystemConfig() {
        SystemConfig config = systemConfigRepository.findAll().stream().findFirst()
            .orElseGet(() -> systemConfigRepository.save(SystemConfig.builder()
                .defaultMode("SIMULATION")
                .autoSwitchToLive(false)
                .dataRetentionYears(5)
                .researchArchiveMonths(6)
                .calculationVersion("v2.3.1")
                .build()));

        return SystemConfigDTO.builder()
            .defaultMode(config.getDefaultMode())
            .autoSwitchToLive(config.isAutoSwitchToLive())
            .dataRetentionYears(config.getDataRetentionYears())
            .researchArchiveMonths(config.getResearchArchiveMonths())
            .calculationVersion(config.getCalculationVersion())
            .updatedAt(config.getUpdatedAt())
            .build();
    }

    @Transactional
    public SystemConfigDTO updateSystemConfig(SystemConfigDTO request) {
        SystemConfig config = systemConfigRepository.findAll().stream().findFirst()
            .orElseGet(SystemConfig::new);

        config.setDefaultMode(request.getDefaultMode());
        config.setAutoSwitchToLive(request.isAutoSwitchToLive());
        config.setDataRetentionYears(request.getDataRetentionYears());
        config.setResearchArchiveMonths(request.getResearchArchiveMonths());
        config.setCalculationVersion(request.getCalculationVersion());

        SystemConfig saved = systemConfigRepository.save(config);
        return SystemConfigDTO.builder()
            .defaultMode(saved.getDefaultMode())
            .autoSwitchToLive(saved.isAutoSwitchToLive())
            .dataRetentionYears(saved.getDataRetentionYears())
            .researchArchiveMonths(saved.getResearchArchiveMonths())
            .calculationVersion(saved.getCalculationVersion())
            .updatedAt(saved.getUpdatedAt())
            .build();
    }

    @Transactional(readOnly = true)
    public List<AgentConfigDTO> listAgentConfigs() {
        return agentConfigRepository.findAll().stream()
            .map(this::mapAgentConfig)
            .collect(Collectors.toList());
    }

    @Transactional
    public AgentConfigDTO upsertAgentConfig(AgentConfigDTO request) {
        AgentConfig config = request.getId() != null
            ? agentConfigRepository.findById(request.getId()).orElse(new AgentConfig())
            : new AgentConfig();

        config.setAgentType(request.getAgentType());
        config.setActive(request.isActive());
        config.setSensitivity(request.getSensitivity());
        config.setUpdateFrequencyMinutes(request.getUpdateFrequencyMinutes());
        config.setFocusAreasJson(JsonMapper.toJson(request.getFocusAreas()));

        return mapAgentConfig(agentConfigRepository.save(config));
    }

    @Transactional(readOnly = true)
    public List<DataSourceConfigDTO> listDataSourceConfigs() {
        return dataSourceConfigRepository.findAll().stream()
            .map(this::mapDataSourceConfig)
            .collect(Collectors.toList());
    }

    @Transactional
    public DataSourceConfigDTO upsertDataSourceConfig(DataSourceConfigDTO request) {
        DataSourceConfig config = request.getId() != null
            ? dataSourceConfigRepository.findById(request.getId()).orElse(new DataSourceConfig())
            : new DataSourceConfig();

        config.setName(request.getName());
        config.setApiKeyStatus(request.getApiKeyStatus());
        config.setPriority(request.getPriority());
        config.setUseForJson(JsonMapper.toJson(request.getUseFor()));

        return mapDataSourceConfig(dataSourceConfigRepository.save(config));
    }

    @Transactional(readOnly = true)
    public UserPreferenceDTO getUserPreferences() {
        UserPreference pref = userPreferenceRepository.findAll().stream().findFirst()
            .orElseGet(() -> userPreferenceRepository.save(UserPreference.builder()
                .theme("Auto")
                .chartType("Candlestick")
                .numberFormat("$1,234.56")
                .timeZone("America/New_York")
                .marketHoursMode("Auto")
                .notificationsJson(JsonMapper.toJson(java.util.Map.of(
                    "agentAlerts", true,
                    "riskLimitBreaches", true,
                    "decisionMilestones", true,
                    "dailySummary", true)))
                .build()));

        return UserPreferenceDTO.builder()
            .theme(pref.getTheme())
            .chartType(pref.getChartType())
            .numberFormat(pref.getNumberFormat())
            .notifications(JsonMapper.fromJson(pref.getNotificationsJson()))
            .timeZone(pref.getTimeZone())
            .marketHoursMode(pref.getMarketHoursMode())
            .updatedAt(pref.getUpdatedAt())
            .build();
    }

    @Transactional
    public UserPreferenceDTO updateUserPreferences(UserPreferenceDTO request) {
        UserPreference pref = userPreferenceRepository.findAll().stream().findFirst()
            .orElseGet(UserPreference::new);

        pref.setTheme(request.getTheme());
        pref.setChartType(request.getChartType());
        pref.setNumberFormat(request.getNumberFormat());
        pref.setNotificationsJson(JsonMapper.toJson(request.getNotifications()));
        pref.setTimeZone(request.getTimeZone());
        pref.setMarketHoursMode(request.getMarketHoursMode());

        UserPreference saved = userPreferenceRepository.save(pref);
        return UserPreferenceDTO.builder()
            .theme(saved.getTheme())
            .chartType(saved.getChartType())
            .numberFormat(saved.getNumberFormat())
            .notifications(JsonMapper.fromJson(saved.getNotificationsJson()))
            .timeZone(saved.getTimeZone())
            .marketHoursMode(saved.getMarketHoursMode())
            .updatedAt(saved.getUpdatedAt())
            .build();
    }

    private AgentConfigDTO mapAgentConfig(AgentConfig config) {
        return AgentConfigDTO.builder()
            .id(config.getId())
            .agentType(config.getAgentType())
            .active(config.isActive())
            .sensitivity(config.getSensitivity())
            .updateFrequencyMinutes(config.getUpdateFrequencyMinutes())
            .focusAreas(JsonMapper.fromJson(config.getFocusAreasJson()))
            .updatedAt(config.getUpdatedAt())
            .build();
    }

    private DataSourceConfigDTO mapDataSourceConfig(DataSourceConfig config) {
        return DataSourceConfigDTO.builder()
            .id(config.getId())
            .name(config.getName())
            .apiKeyStatus(config.getApiKeyStatus())
            .priority(config.getPriority())
            .useFor(JsonMapper.fromJson(config.getUseForJson()))
            .updatedAt(config.getUpdatedAt())
            .build();
    }
}
