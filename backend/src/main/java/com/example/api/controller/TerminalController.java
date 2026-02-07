package com.example.api.controller;

import com.example.api.dto.TerminalCommandRequestDTO;
import com.example.api.dto.TerminalCommandResponseDTO;
import com.example.api.dto.TerminalShortcutDTO;
import com.example.application.service.TerminalCommandService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/terminal")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Terminal Mode", description = "Terminal command execution for UI parity")
public class TerminalController {

    private final TerminalCommandService terminalCommandService;

    @PostMapping("/execute")
    @Operation(summary = "Execute terminal command")
    @ApiResponse(responseCode = "200", description = "Command executed")
    public ResponseEntity<TerminalCommandResponseDTO> execute(@RequestBody TerminalCommandRequestDTO request) {
        log.info("POST /api/v1/terminal/execute - Executing command");
        return ResponseEntity.ok(terminalCommandService.execute(request.getCommand()));
    }

    @GetMapping("/shortcuts")
    @Operation(summary = "List terminal shortcuts")
    @ApiResponse(responseCode = "200", description = "Shortcuts retrieved")
    public ResponseEntity<List<TerminalShortcutDTO>> listShortcuts() {
        log.info("GET /api/v1/terminal/shortcuts - Listing shortcuts");
        return ResponseEntity.ok(terminalCommandService.listShortcuts());
    }

    @GetMapping("/commands")
    @Operation(summary = "List terminal commands")
    @ApiResponse(responseCode = "200", description = "Commands retrieved")
    public ResponseEntity<List<String>> listCommands() {
        log.info("GET /api/v1/terminal/commands - Listing commands");
        return ResponseEntity.ok(terminalCommandService.listCommands());
    }
}
