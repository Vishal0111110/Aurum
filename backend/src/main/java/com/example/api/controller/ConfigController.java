package com.example.api.controller;

import com.example.api.dto.*;
import com.example.application.service.ConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/config")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Configuration", description = "System, agent, data source, and user preferences")
public class ConfigController {

    private final ConfigService configService;

    @GetMapping("/system")
    @Operation(summary = "Get system config")
    @ApiResponse(responseCode = "200", description = "System config retrieved")
    public ResponseEntity<SystemConfigDTO> getSystemConfig() {
        log.info("GET /api/v1/config/system - Fetching system config");
        return ResponseEntity.ok(configService.getSystemConfig());
    }

    @PutMapping("/system")
    @Operation(summary = "Update system config")
    @ApiResponse(responseCode = "200", description = "System config updated")
    public ResponseEntity<SystemConfigDTO> updateSystemConfig(@RequestBody SystemConfigDTO request) {
        log.info("PUT /api/v1/config/system - Updating system config");
        return ResponseEntity.ok(configService.updateSystemConfig(request));
    }

    @GetMapping("/agents")
    @Operation(summary = "List agent configs")
    @ApiResponse(responseCode = "200", description = "Agent configs retrieved")
    public ResponseEntity<List<AgentConfigDTO>> listAgentConfigs() {
        log.info("GET /api/v1/config/agents - Listing agent configs");
        return ResponseEntity.ok(configService.listAgentConfigs());
    }

    @PutMapping("/agents")
    @Operation(summary = "Upsert agent config")
    @ApiResponse(responseCode = "200", description = "Agent config updated")
    public ResponseEntity<AgentConfigDTO> upsertAgentConfig(@RequestBody AgentConfigDTO request) {
        log.info("PUT /api/v1/config/agents - Upserting agent config");
        return ResponseEntity.ok(configService.upsertAgentConfig(request));
    }

    @GetMapping("/data-sources")
    @Operation(summary = "List data source configs")
    @ApiResponse(responseCode = "200", description = "Data source configs retrieved")
    public ResponseEntity<List<DataSourceConfigDTO>> listDataSourceConfigs() {
        log.info("GET /api/v1/config/data-sources - Listing data source configs");
        return ResponseEntity.ok(configService.listDataSourceConfigs());
    }

    @PutMapping("/data-sources")
    @Operation(summary = "Upsert data source config")
    @ApiResponse(responseCode = "200", description = "Data source config updated")
    public ResponseEntity<DataSourceConfigDTO> upsertDataSourceConfig(@RequestBody DataSourceConfigDTO request) {
        log.info("PUT /api/v1/config/data-sources - Upserting data source config");
        return ResponseEntity.ok(configService.upsertDataSourceConfig(request));
    }

    @GetMapping("/preferences")
    @Operation(summary = "Get user preferences")
    @ApiResponse(responseCode = "200", description = "User preferences retrieved")
    public ResponseEntity<UserPreferenceDTO> getUserPreferences() {
        log.info("GET /api/v1/config/preferences - Fetching user preferences");
        return ResponseEntity.ok(configService.getUserPreferences());
    }

    @PutMapping("/preferences")
    @Operation(summary = "Update user preferences")
    @ApiResponse(responseCode = "200", description = "User preferences updated")
    public ResponseEntity<UserPreferenceDTO> updateUserPreferences(@RequestBody UserPreferenceDTO request) {
        log.info("PUT /api/v1/config/preferences - Updating user preferences");
        return ResponseEntity.ok(configService.updateUserPreferences(request));
    }
}
