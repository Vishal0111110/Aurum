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

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResearchService {

    private final HypothesisRepository hypothesisRepository;
    private final BacktestRunRepository backtestRunRepository;
    private final PaperTradeSessionRepository paperTradeSessionRepository;
    private final PromotionChecklistRepository promotionChecklistRepository;

    @Transactional(readOnly = true)
    public List<HypothesisDTO> listHypotheses() {
        return hypothesisRepository.findAll().stream()
            .map(this::mapHypothesis)
            .collect(Collectors.toList());
    }

    @Transactional
    public HypothesisDTO createHypothesis(HypothesisDTO request) {
        Hypothesis hypothesis = Hypothesis.builder()
            .name(request.getName())
            .status(request.getStatus() == null ? Hypothesis.Status.ACTIVE : request.getStatus())
            .objective(request.getObjective())
            .constraintsJson(JsonMapper.toJson(request.getConstraints()))
            .failureCriteriaJson(JsonMapper.toJson(request.getFailureCriteria()))
            .timeHorizonUnit(request.getTimeHorizonUnit())
            .confidence(request.getConfidence())
            .build();

        Hypothesis saved = hypothesisRepository.save(hypothesis);

        promotionChecklistRepository.save(PromotionChecklist.builder()
            .hypothesis(saved)
            .minBacktestMet(false)
            .sharpeMet(false)
            .capitalRelevanceMet(false)
            .paperTradingDays(0)
            .requiredPaperTradingDays(30)
            .readyForPromotion(false)
            .build());

        return mapHypothesis(saved);
    }

    @Transactional(readOnly = true)
    public HypothesisDTO getHypothesis(Long id) {
        Hypothesis hypothesis = hypothesisRepository.findById(id)
            .orElseThrow(() -> new BusinessException("HYPOTHESIS_NOT_FOUND", "Hypothesis not found"));
        return mapHypothesis(hypothesis);
    }

    @Transactional
    public HypothesisDTO updateHypothesis(Long id, HypothesisDTO request) {
        Hypothesis hypothesis = hypothesisRepository.findById(id)
            .orElseThrow(() -> new BusinessException("HYPOTHESIS_NOT_FOUND", "Hypothesis not found"));

        hypothesis.setName(request.getName());
        hypothesis.setObjective(request.getObjective());
        hypothesis.setConstraintsJson(JsonMapper.toJson(request.getConstraints()));
        hypothesis.setFailureCriteriaJson(JsonMapper.toJson(request.getFailureCriteria()));
        hypothesis.setTimeHorizonUnit(request.getTimeHorizonUnit());
        hypothesis.setConfidence(request.getConfidence());
        if (request.getStatus() != null) {
            hypothesis.setStatus(request.getStatus());
        }

        return mapHypothesis(hypothesisRepository.save(hypothesis));
    }

    @Transactional
    public HypothesisDTO archiveHypothesis(Long id) {
        Hypothesis hypothesis = hypothesisRepository.findById(id)
            .orElseThrow(() -> new BusinessException("HYPOTHESIS_NOT_FOUND", "Hypothesis not found"));
        hypothesis.setStatus(Hypothesis.Status.ARCHIVED);
        return mapHypothesis(hypothesisRepository.save(hypothesis));
    }

    @Transactional
    public BacktestRunDTO runBacktest(Long hypothesisId, BacktestRequestDTO request) {
        Hypothesis hypothesis = hypothesisRepository.findById(hypothesisId)
            .orElseThrow(() -> new BusinessException("HYPOTHESIS_NOT_FOUND", "Hypothesis not found"));

        BacktestRun run = BacktestRun.builder()
            .hypothesis(hypothesis)
            .startDate(request.getStartDate())
            .endDate(request.getEndDate())
            .initialCapital(request.getInitialCapital())
            .metricsJson(JsonMapper.toJson(request.getParameters()))
            .status(BacktestRun.Status.COMPLETED)
            .build();

        BacktestRun saved = backtestRunRepository.save(run);
        return mapBacktest(saved);
    }

    @Transactional(readOnly = true)
    public List<BacktestRunDTO> listBacktests(Long hypothesisId) {
        return backtestRunRepository.findByHypothesisIdOrderByCreatedAtDesc(hypothesisId)
            .stream()
            .map(this::mapBacktest)
            .collect(Collectors.toList());
    }

    @Transactional
    public PaperTradeSessionDTO startPaperTrading(Long hypothesisId, PaperTradeSessionDTO request) {
        Hypothesis hypothesis = hypothesisRepository.findById(hypothesisId)
            .orElseThrow(() -> new BusinessException("HYPOTHESIS_NOT_FOUND", "Hypothesis not found"));

        PaperTradeSession session = PaperTradeSession.builder()
            .hypothesis(hypothesis)
            .status(PaperTradeSession.Status.RUNNING)
            .capitalDeployed(request.getCapitalDeployed())
            .metricsJson(JsonMapper.toJson(request.getMetrics()))
            .build();

        PaperTradeSession saved = paperTradeSessionRepository.save(session);
        return mapPaperTrade(saved);
    }

    @Transactional
    public PaperTradeSessionDTO stopPaperTrading(Long hypothesisId) {
        PaperTradeSession session = paperTradeSessionRepository.findTopByHypothesisIdOrderByStartedAtDesc(hypothesisId)
            .orElseThrow(() -> new BusinessException("PAPER_TRADING_NOT_FOUND", "Paper trading session not found"));

        session.setStatus(PaperTradeSession.Status.STOPPED);
        session.setEndedAt(LocalDateTime.now());
        return mapPaperTrade(paperTradeSessionRepository.save(session));
    }

    @Transactional(readOnly = true)
    public PaperTradeSessionDTO getPaperTradingStatus(Long hypothesisId) {
        return paperTradeSessionRepository.findTopByHypothesisIdOrderByStartedAtDesc(hypothesisId)
            .map(this::mapPaperTrade)
            .orElseThrow(() -> new BusinessException("PAPER_TRADING_NOT_FOUND", "Paper trading session not found"));
    }

    @Transactional(readOnly = true)
    public PromotionChecklistDTO getPromotionChecklist(Long hypothesisId) {
        PromotionChecklist checklist = promotionChecklistRepository.findByHypothesisId(hypothesisId)
            .orElseThrow(() -> new BusinessException("PROMOTION_CHECKLIST_NOT_FOUND", "Promotion checklist not found"));
        return mapChecklist(checklist);
    }

    @Transactional
    public PromotionChecklistDTO requestPromotion(Long hypothesisId) {
        PromotionChecklist checklist = promotionChecklistRepository.findByHypothesisId(hypothesisId)
            .orElseThrow(() -> new BusinessException("PROMOTION_CHECKLIST_NOT_FOUND", "Promotion checklist not found"));

        boolean ready = checklist.isMinBacktestMet() && checklist.isSharpeMet()
            && checklist.isCapitalRelevanceMet()
            && checklist.getPaperTradingDays() != null
            && checklist.getPaperTradingDays() >= checklist.getRequiredPaperTradingDays();

        checklist.setReadyForPromotion(ready);
        return mapChecklist(promotionChecklistRepository.save(checklist));
    }

    private HypothesisDTO mapHypothesis(Hypothesis hypothesis) {
        return HypothesisDTO.builder()
            .id(hypothesis.getId())
            .name(hypothesis.getName())
            .status(hypothesis.getStatus())
            .objective(hypothesis.getObjective())
            .constraints(JsonMapper.fromJson(hypothesis.getConstraintsJson()))
            .failureCriteria(JsonMapper.fromJson(hypothesis.getFailureCriteriaJson()))
            .timeHorizonUnit(hypothesis.getTimeHorizonUnit())
            .confidence(hypothesis.getConfidence())
            .createdAt(hypothesis.getCreatedAt())
            .updatedAt(hypothesis.getUpdatedAt())
            .build();
    }

    private BacktestRunDTO mapBacktest(BacktestRun run) {
        return BacktestRunDTO.builder()
            .id(run.getId())
            .hypothesisId(run.getHypothesis().getId())
            .startDate(run.getStartDate())
            .endDate(run.getEndDate())
            .initialCapital(run.getInitialCapital())
            .metrics(JsonMapper.fromJson(run.getMetricsJson()))
            .status(run.getStatus())
            .createdAt(run.getCreatedAt())
            .build();
    }

    private PaperTradeSessionDTO mapPaperTrade(PaperTradeSession session) {
        return PaperTradeSessionDTO.builder()
            .id(session.getId())
            .hypothesisId(session.getHypothesis().getId())
            .status(session.getStatus())
            .capitalDeployed(session.getCapitalDeployed())
            .metrics(JsonMapper.fromJson(session.getMetricsJson()))
            .startedAt(session.getStartedAt())
            .endedAt(session.getEndedAt())
            .build();
    }

    private PromotionChecklistDTO mapChecklist(PromotionChecklist checklist) {
        return PromotionChecklistDTO.builder()
            .hypothesisId(checklist.getHypothesis().getId())
            .minBacktestMet(checklist.isMinBacktestMet())
            .sharpeMet(checklist.isSharpeMet())
            .capitalRelevanceMet(checklist.isCapitalRelevanceMet())
            .paperTradingDays(checklist.getPaperTradingDays())
            .requiredPaperTradingDays(checklist.getRequiredPaperTradingDays())
            .readyForPromotion(checklist.isReadyForPromotion())
            .updatedAt(checklist.getUpdatedAt())
            .build();
    }
}
