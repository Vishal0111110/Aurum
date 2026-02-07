package com.example.api.controller;

import com.example.api.dto.*;
import com.example.application.service.DecisionJournalService;
import com.example.domain.entity.DecisionEntry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/journal")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Decision Journal", description = "Decision journaling and attribution")
public class DecisionJournalController {

    private final DecisionJournalService decisionJournalService;

    @GetMapping("/entries")
    @Operation(summary = "List decision entries")
    @ApiResponse(responseCode = "200", description = "Decision entries retrieved")
    public ResponseEntity<List<DecisionEntryDTO>> listEntries() {
        log.info("GET /api/v1/journal/entries - Listing decision entries");
        return ResponseEntity.ok(decisionJournalService.listEntries());
    }

    @PostMapping("/entries")
    @Operation(summary = "Create decision entry")
    @ApiResponse(responseCode = "201", description = "Decision entry created")
    public ResponseEntity<DecisionEntryDTO> createEntry(@RequestBody DecisionEntryDTO request) {
        log.info("POST /api/v1/journal/entries - Creating decision entry");
        return ResponseEntity.status(HttpStatus.CREATED).body(decisionJournalService.createEntry(request));
    }

    @GetMapping("/entries/{id}")
    @Operation(summary = "Get decision entry")
    @ApiResponse(responseCode = "200", description = "Decision entry retrieved")
    public ResponseEntity<DecisionEntryDTO> getEntry(@PathVariable Long id) {
        log.info("GET /api/v1/journal/entries/{} - Fetching decision entry", id);
        return ResponseEntity.ok(decisionJournalService.getEntry(id));
    }

    @PostMapping("/entries/{id}/complete")
    @Operation(summary = "Mark decision complete")
    @ApiResponse(responseCode = "200", description = "Decision updated")
    public ResponseEntity<DecisionEntryDTO> markComplete(@PathVariable Long id, @RequestParam(required = false) DecisionEntry.Outcome outcome) {
        log.info("POST /api/v1/journal/entries/{}/complete - Marking decision complete", id);
        return ResponseEntity.ok(decisionJournalService.markComplete(id, outcome));
    }

    @PostMapping("/entries/{id}/notes")
    @Operation(summary = "Add decision note")
    @ApiResponse(responseCode = "201", description = "Decision note added")
    public ResponseEntity<DecisionNoteDTO> addNote(@PathVariable Long id, @RequestBody DecisionNoteDTO request) {
        log.info("POST /api/v1/journal/entries/{}/notes - Adding note", id);
        return ResponseEntity.status(HttpStatus.CREATED).body(decisionJournalService.addNote(id, request));
    }

    @GetMapping("/entries/{id}/notes")
    @Operation(summary = "List decision notes")
    @ApiResponse(responseCode = "200", description = "Decision notes retrieved")
    public ResponseEntity<List<DecisionNoteDTO>> listNotes(@PathVariable Long id) {
        log.info("GET /api/v1/journal/entries/{}/notes - Listing notes", id);
        return ResponseEntity.ok(decisionJournalService.listNotes(id));
    }

    @GetMapping("/entries/{id}/attribution")
    @Operation(summary = "Get decision attribution")
    @ApiResponse(responseCode = "200", description = "Decision attribution retrieved")
    public ResponseEntity<DecisionAttributionDTO> getAttribution(@PathVariable Long id) {
        log.info("GET /api/v1/journal/entries/{}/attribution - Fetching attribution", id);
        return ResponseEntity.ok(decisionJournalService.getAttribution(id));
    }

    @PutMapping("/entries/{id}/attribution")
    @Operation(summary = "Upsert decision attribution")
    @ApiResponse(responseCode = "200", description = "Decision attribution updated")
    public ResponseEntity<DecisionAttributionDTO> upsertAttribution(@PathVariable Long id, @RequestBody DecisionAttributionDTO request) {
        log.info("PUT /api/v1/journal/entries/{}/attribution - Updating attribution", id);
        return ResponseEntity.ok(decisionJournalService.upsertAttribution(id, request));
    }

    @PostMapping("/entries/{id}/replay")
    @Operation(summary = "Add replay scenario")
    @ApiResponse(responseCode = "201", description = "Replay scenario added")
    public ResponseEntity<DecisionReplayScenarioDTO> addReplayScenario(@PathVariable Long id, @RequestBody DecisionReplayScenarioDTO request) {
        log.info("POST /api/v1/journal/entries/{}/replay - Adding replay scenario", id);
        return ResponseEntity.status(HttpStatus.CREATED).body(decisionJournalService.addReplayScenario(id, request));
    }

    @GetMapping("/entries/{id}/replay")
    @Operation(summary = "List replay scenarios")
    @ApiResponse(responseCode = "200", description = "Replay scenarios retrieved")
    public ResponseEntity<List<DecisionReplayScenarioDTO>> listReplayScenarios(@PathVariable Long id) {
        log.info("GET /api/v1/journal/entries/{}/replay - Listing replay scenarios", id);
        return ResponseEntity.ok(decisionJournalService.listReplayScenarios(id));
    }
}
