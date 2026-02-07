package com.example.application.service;

import com.example.api.dto.SystemConfigDTO;
import com.example.api.dto.UserPreferenceDTO;
import com.example.domain.entity.SystemConfig;
import com.example.domain.entity.UserPreference;
import com.example.domain.repository.AgentConfigRepository;
import com.example.domain.repository.DataSourceConfigRepository;
import com.example.domain.repository.SystemConfigRepository;
import com.example.domain.repository.UserPreferenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConfigService Tests")
class ConfigServiceTest {

    private ConfigService configService;

    @Mock
    private SystemConfigRepository systemConfigRepository;
    @Mock
    private AgentConfigRepository agentConfigRepository;
    @Mock
    private DataSourceConfigRepository dataSourceConfigRepository;
    @Mock
    private UserPreferenceRepository userPreferenceRepository;

    @BeforeEach
    void setUp() {
        configService = new ConfigService(
            systemConfigRepository,
            agentConfigRepository,
            dataSourceConfigRepository,
            userPreferenceRepository);
    }

    @Test
    @DisplayName("Should return default system config when none exists")
    void testGetSystemConfig_Default() {
        when(systemConfigRepository.findAll()).thenReturn(List.of());
        when(systemConfigRepository.save(any(SystemConfig.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SystemConfigDTO response = configService.getSystemConfig();

        assertEquals("SIMULATION", response.getDefaultMode());
        verify(systemConfigRepository, times(1)).save(any(SystemConfig.class));
    }

    @Test
    @DisplayName("Should update user preferences")
    void testUpdateUserPreferences() {
        when(userPreferenceRepository.findAll()).thenReturn(List.of(new UserPreference()));
        when(userPreferenceRepository.save(any(UserPreference.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserPreferenceDTO response = configService.updateUserPreferences(UserPreferenceDTO.builder()
            .theme("Dark")
            .chartType("Candlestick")
            .build());

        assertEquals("Dark", response.getTheme());
        verify(userPreferenceRepository, times(1)).save(any(UserPreference.class));
    }
}
