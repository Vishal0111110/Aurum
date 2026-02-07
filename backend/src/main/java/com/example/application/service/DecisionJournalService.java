package com.example.application.service;

import com.example.api.dto.*;
import com.example.application.util.JsonMapper;
import com.example.domain.entity.*;
import com.example.domain.exception.BusinessException;
import com.example.domain.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DecisionJournalService {

    private final DecisionEntryRepository decisionEntryRepository;
    private final DecisionNoteRepository decisionNoteRepository;
    private final DecisionAttributionRepository decisionAttributionRepository;
    private final DecisionReplayScenarioRepository decisionReplayScenarioRepository;

    @Transactional(readOnly = true)
    public List<DecisionEntryDTO> listEntries() {
        return decisionEntryRepository.findAllByOrderByTimestampDesc().stream()
            .map(this::mapEntry)
            .collect(Collectors.toList());
    }

    @Transactional
    public DecisionEntryDTO createEntry(DecisionEntryDTO request) {
        DecisionEntry entry = DecisionEntry.builder()
            .timestamp(request.getTimestamp() == null ? LocalDateTime.now() : request.getTimestamp())
            .symbol(request.getSymbol())
            .actionType(request.getActionType())
            .intent(request.getIntent())
            .constraintsJson(JsonMapper.toJson(request.getConstraints()))
            .expectedHorizonDays(request.getExpectedHorizonDays())
            .confidence(request.getConfidence())
            .failureDefinition(request.getFailureDefinition())
            .entryPrice(request.getEntryPrice())
            .size(request.getSize())
            .capitalAllocated(request.getCapitalAllocated())
            .riskScore(request.getRiskScore())
            .outcome(request.getOutcome() == null ? DecisionEntry.Outcome.PENDING : request.getOutcome())
            .locked(true)
            .build();

        DecisionEntry saved = decisionEntryRepository.save(entry);
        return mapEntry(saved);
    }

    @Transactional(readOnly = true)
    public DecisionEntryDTO getEntry(Long id) {
        DecisionEntry entry = decisionEntryRepository.findById(id)
            .orElseThrow(() -> new BusinessException("DECISION_NOT_FOUND", "Decision entry not found"));
        return mapEntry(entry);
    }

    @Transactional
    public DecisionEntryDTO markComplete(Long id, DecisionEntry.Outcome outcome) {
        DecisionEntry entry = decisionEntryRepository.findById(id)
            .orElseThrow(() -> new BusinessException("DECISION_NOT_FOUND", "Decision entry not found"));
        entry.setOutcome(outcome == null ? DecisionEntry.Outcome.SUCCESS : outcome);
        return mapEntry(decisionEntryRepository.save(entry));
    }

    @Transactional
    public DecisionNoteDTO addNote(Long entryId, DecisionNoteDTO request) {
        DecisionEntry entry = decisionEntryRepository.findById(entryId)
            .orElseThrow(() -> new BusinessException("DECISION_NOT_FOUND", "Decision entry not found"));

        DecisionNote note = DecisionNote.builder()
            .decisionEntry(entry)
            .note(request.getNote())
            .build();

        DecisionNote saved = decisionNoteRepository.save(note);
        return mapNote(saved);
    }

    @Transactional(readOnly = true)
    public List<DecisionNoteDTO> listNotes(Long entryId) {
        return decisionNoteRepository.findByDecisionEntryIdOrderByCreatedAtDesc(entryId)
            .stream()
            .map(this::mapNote)
            .collect(Collectors.toList());
    }

    @Transactional
    public DecisionAttributionDTO upsertAttribution(Long entryId, DecisionAttributionDTO request) {
        DecisionEntry entry = decisionEntryRepository.findById(entryId)
            .orElseThrow(() -> new BusinessException("DECISION_NOT_FOUND", "Decision entry not found"));

        DecisionAttribution attribution = decisionAttributionRepository.findByDecisionEntryId(entryId)
            .orElseGet(() -> DecisionAttribution.builder().decisionEntry(entry).build());

        attribution.setCurrentPnl(request.getCurrentPnl());
        attribution.setReturnPercent(request.getReturnPercent());
        attribution.setDaysHeld(request.getDaysHeld());
        attribution.setDrawdownPercent(request.getDrawdownPercent());
        attribution.setFactorAttributionJson(JsonMapper.toJson(request.getFactorAttribution()));
        attribution.setHorizonStatus(request.getHorizonStatus());

        return mapAttribution(decisionAttributionRepository.save(attribution));
    }

    @Transactional(readOnly = true)
    public DecisionAttributionDTO getAttribution(Long entryId) {
        DecisionEntry entry = decisionEntryRepository.findById(entryId)
            .orElseThrow(() -> new BusinessException("DECISION_NOT_FOUND", "Decision entry not found"));

        return decisionAttributionRepository.findByDecisionEntryId(entryId)
            .map(this::mapAttribution)
            .orElseGet(() -> DecisionAttributionDTO.builder()
                .decisionEntryId(entry.getId())
                .currentPnl(BigDecimal.ZERO)
                .returnPercent(BigDecimal.ZERO)
                .daysHeld(0)
                .drawdownPercent(BigDecimal.ZERO)
                .factorAttribution(Collections.emptyMap())
                .horizonStatus("UNKNOWN")
                .build());
    }

    @Transactional
    public DecisionReplayScenarioDTO addReplayScenario(Long entryId, DecisionReplayScenarioDTO request) {
        DecisionEntry entry = decisionEntryRepository.findById(entryId)
            .orElseThrow(() -> new BusinessException("DECISION_NOT_FOUND", "Decision entry not found"));

        DecisionReplayScenario scenario = DecisionReplayScenario.builder()
            .decisionEntry(entry)
            .scenarioName(request.getScenarioName())
            .outcomeJson(JsonMapper.toJson(request.getOutcome()))
            .build();

        DecisionReplayScenario saved = decisionReplayScenarioRepository.save(scenario);
        return mapScenario(saved);
    }

    @Transactional(readOnly = true)
    public List<DecisionReplayScenarioDTO> listReplayScenarios(Long entryId) {
        return decisionReplayScenarioRepository.findByDecisionEntryIdOrderByCreatedAtDesc(entryId)
            .stream()
            .map(this::mapScenario)
            .collect(Collectors.toList());
    }

    private DecisionEntryDTO mapEntry(DecisionEntry entry) {
        return DecisionEntryDTO.builder()
            .id(entry.getId())
            .timestamp(entry.getTimestamp())
            .symbol(entry.getSymbol())
            .actionType(entry.getActionType())
            .intent(entry.getIntent())
            .constraints(JsonMapper.fromJson(entry.getConstraintsJson()))
            .expectedHorizonDays(entry.getExpectedHorizonDays())
            .confidence(entry.getConfidence())
            .failureDefinition(entry.getFailureDefinition())
            .entryPrice(entry.getEntryPrice())
            .size(entry.getSize())
            .capitalAllocated(entry.getCapitalAllocated())
            .riskScore(entry.getRiskScore())
            .outcome(entry.getOutcome())
            .locked(entry.isLocked())
            .createdAt(entry.getCreatedAt())
            .updatedAt(entry.getUpdatedAt())
            .build();
    }

    private DecisionNoteDTO mapNote(DecisionNote note) {
        return DecisionNoteDTO.builder()
            .id(note.getId())
            .decisionEntryId(note.getDecisionEntry().getId())
            .note(note.getNote())
            .createdAt(note.getCreatedAt())
            .build();
    }

    private DecisionAttributionDTO mapAttribution(DecisionAttribution attribution) {
        return DecisionAttributionDTO.builder()
            .decisionEntryId(attribution.getDecisionEntry().getId())
            .currentPnl(attribution.getCurrentPnl())
            .returnPercent(attribution.getReturnPercent())
            .daysHeld(attribution.getDaysHeld())
            .drawdownPercent(attribution.getDrawdownPercent())
            .factorAttribution(JsonMapper.fromJson(attribution.getFactorAttributionJson()))
            .horizonStatus(attribution.getHorizonStatus())
            .createdAt(attribution.getCreatedAt())
            .build();
    }

    private DecisionReplayScenarioDTO mapScenario(DecisionReplayScenario scenario) {
        return DecisionReplayScenarioDTO.builder()
            .id(scenario.getId())
            .decisionEntryId(scenario.getDecisionEntry().getId())
            .scenarioName(scenario.getScenarioName())
            .outcome(JsonMapper.fromJson(scenario.getOutcomeJson()))
            .createdAt(scenario.getCreatedAt())
            .build();
    }
}
