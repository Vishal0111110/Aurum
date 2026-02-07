package com.example.application.service;

import com.example.api.dto.*;
import com.example.domain.entity.AgentAssessment;
import com.example.domain.entity.DecisionEntry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TerminalCommandService {

    private static final List<String> SUPPORTED_MODES = List.of("LIVE", "SIMULATION", "RESEARCH");

    private final ConfigService configService;
    private final PortfolioService portfolioService;
    private final DecisionJournalService decisionJournalService;
    private final RiskService riskService;
    private final ResearchService researchService;
    private final BehaviorService behaviorService;
    private final MarketRealityService marketRealityService;
    private final AgentService agentService;
    private final MarketNewsService marketNewsService;

    public TerminalCommandResponseDTO execute(String commandLine) {
        if (commandLine == null || commandLine.isBlank()) {
            return helpResponse();
        }

        ParsedCommand parsed = parse(commandLine);
        if (parsed.args().isEmpty()) {
            return helpResponse();
        }

        String root = parsed.args().get(0).toLowerCase(Locale.US);
        List<String> args = parsed.args().subList(1, parsed.args().size());

        try {
            return switch (root) {
                case "help", "ui" -> handleHelp(args);
                case "open" -> handleOpen(args);
                case "mode" -> handleMode(args, parsed.options());
                case "portfolio" -> handlePortfolio(args, parsed.options());
                case "risk" -> handleRisk(args, parsed.options());
                case "research" -> handleResearch(args, parsed.options());
                case "journal" -> handleJournal(args, parsed.options());
                case "agents" -> handleAgents(args, parsed.options());
                case "behavior" -> handleBehavior(args, parsed.options());
                case "market" -> handleMarket(args, parsed.options());
                case "news" -> handleNews(args, parsed.options());
                case "config" -> handleConfig(args, parsed.options());
                default -> TerminalCommandResponseDTO.builder()
                    .success(false)
                    .output("Unknown command. Type 'help' to list commands.")
                    .suggestions(List.of("help", "ui open --screen dashboard"))
                    .build();
            };
        } catch (Exception ex) {
            log.warn("Terminal command failed: {}", commandLine, ex);
            return TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Error: " + ex.getMessage())
                .suggestions(List.of("help"))
                .build();
        }
    }

    public List<TerminalShortcutDTO> listShortcuts() {
        return List.of(
            TerminalShortcutDTO.builder().key("Ctrl+P").description("Quick position search").command("portfolio positions").build(),
            TerminalShortcutDTO.builder().key("Ctrl+J").description("Open decision journal").command("open journal").build(),
            TerminalShortcutDTO.builder().key("Ctrl+R").description("Open research lab").command("open research").build(),
            TerminalShortcutDTO.builder().key("Ctrl+K").description("Command palette").command("help").build(),
            TerminalShortcutDTO.builder().key("Ctrl+/").description("Show shortcuts").command("shortcuts").build(),
            TerminalShortcutDTO.builder().key("Esc").description("Close modal/cancel action").command("cancel").build(),
            TerminalShortcutDTO.builder().key("Ctrl+S").description("Save current work").command("save").build()
        );
    }

    public List<String> listCommands() {
        return List.of(
            "help",
            "open <screen>",
            "mode",
            "mode set <LIVE|SIMULATION|RESEARCH> [--force]",
            "portfolio status",
            "portfolio positions",
            "portfolio performance",
            "portfolio add <ticker> <qty> <price> [assetType] [exchange]",
            "portfolio sell <ticker> <qty> <price>",
            "portfolio remove <ticker>",
            "risk summary",
            "risk stress [--vol 2] [--corr 0.2] [--liq 30]",
            "risk limits",
            "risk exposure",
            "risk drawdown",
            "research list",
            "research get <id>",
            "research create --name <name> [--objective <text>]",
            "research archive <id>",
            "journal list [--limit 10]",
            "journal get <id>",
            "journal add --symbol <SYM> --action <BUY|SELL|ADJUST|RESEARCH_PROMOTION|MANUAL> --intent <text>",
            "agents list",
            "agents arbitration",
            "agents assessment <RISK|ALPHA|DEVILS_ADVOCATE|BEHAVIORAL>",
            "behavior patterns",
            "behavior metrics",
            "behavior disagreements",
            "market sources",
            "market price <symbol>",
            "market executions",
            "market slippage",
            "news latest",
            "news recent [--hours 24]",
            "news symbol <SYM>",
            "news fetch <SYM> [--days 7]",
            "news fetch <SYM> --from YYYY-MM-DD --to YYYY-MM-DD",
            "news reports",
            "news reports <symbol>",
            "config show"
        );
    }

    private TerminalCommandResponseDTO handleHelp(List<String> args) {
        if (!args.isEmpty() && "open".equalsIgnoreCase(args.get(0))) {
            return handleOpen(args.subList(1, args.size()));
        }
        return helpResponse();
    }

    private TerminalCommandResponseDTO helpResponse() {
        return TerminalCommandResponseDTO.builder()
            .success(true)
            .output(String.join("\n",
                "AURUM Terminal Mode",
                "Screens: dashboard | risk | research | journal | agents | behavior | market | config",
                "Use: open <screen>",
                "Type: help for command list"
            ))
            .suggestions(List.of("open dashboard", "portfolio status", "mode"))
            .build();
    }

    private TerminalCommandResponseDTO handleOpen(List<String> args) {
        if (args.isEmpty()) {
            return TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Screen required. Example: open dashboard")
                .suggestions(List.of("open dashboard", "open risk"))
                .build();
        }
        String screen = args.get(0).toLowerCase(Locale.US);
        return TerminalCommandResponseDTO.builder()
            .success(true)
            .screen(screen)
            .output(screenHelp(screen))
            .build();
    }

    private String screenHelp(String screen) {
        return switch (screen) {
            case "dashboard" -> String.join("\n",
                "Portfolio Dashboard",
                "Commands:",
                "  portfolio status",
                "  portfolio positions",
                "  portfolio performance",
                "  mode"
            );
            case "risk" -> String.join("\n",
                "Risk Decomposition",
                "Commands:",
                "  risk summary",
                "  risk stress --vol 2 --corr 0.2 --liq 30",
                "  risk limits",
                "  risk exposure",
                "  risk drawdown"
            );
            case "research" -> String.join("\n",
                "Research Lab",
                "Commands:",
                "  research list",
                "  research get <id>",
                "  research create --name <name> --objective <text>",
                "  research archive <id>"
            );
            case "journal" -> String.join("\n",
                "Decision Journal",
                "Commands:",
                "  journal list --limit 10",
                "  journal get <id>",
                "  journal add --symbol XYZ --action BUY --intent \"Reason\""
            );
            case "agents" -> String.join("\n",
                "Agent Advisory",
                "Commands:",
                "  agents list",
                "  agents arbitration",
                "  agents assessment RISK"
            );
            case "behavior" -> String.join("\n",
                "Behavioral Analytics",
                "Commands:",
                "  behavior patterns",
                "  behavior metrics",
                "  behavior disagreements"
            );
            case "market" -> String.join("\n",
                "Market Reality",
                "Commands:",
                "  market sources",
                "  market price XYZ",
                "  market executions",
                "  market slippage",
                "  news latest",
                "  news recent --hours 24",
                "  news symbol XYZ"
            );
            case "config" -> String.join("\n",
                "Configuration",
                "Commands:",
                "  config show",
                "  mode set SIMULATION|RESEARCH|LIVE --force"
            );
            default -> "Unknown screen. Use: open dashboard|risk|research|journal|agents|behavior|market|config";
        };
    }

    private TerminalCommandResponseDTO handleMode(List<String> args, Map<String, String> options) {
        if (args.isEmpty()) {
            SystemConfigDTO config = configService.getSystemConfig();
            return TerminalCommandResponseDTO.builder()
                .success(true)
                .output("Current Mode: " + config.getDefaultMode())
                .data(config)
                .build();
        }
        if ("set".equalsIgnoreCase(args.get(0))) {
            String mode = args.size() > 1 ? args.get(1) : options.get("mode");
            if (mode == null || mode.isBlank()) {
                return TerminalCommandResponseDTO.builder()
                    .success(false)
                    .output("Mode required. Example: mode set SIMULATION")
                    .build();
            }
            String normalized = mode.trim().toUpperCase(Locale.US);
            if (!SUPPORTED_MODES.contains(normalized)) {
                return TerminalCommandResponseDTO.builder()
                    .success(false)
                    .output("Invalid mode. Use LIVE, SIMULATION, or RESEARCH.")
                    .build();
            }
            boolean force = Boolean.parseBoolean(options.getOrDefault("force", "false"));
            if ("LIVE".equals(normalized) && !force) {
                return TerminalCommandResponseDTO.builder()
                    .success(false)
                    .output("LIVE mode requires confirmation. Re-run with --force.")
                    .build();
            }
            SystemConfigDTO current = configService.getSystemConfig();
            SystemConfigDTO updated = SystemConfigDTO.builder()
                .defaultMode(normalized)
                .autoSwitchToLive(current.isAutoSwitchToLive())
                .dataRetentionYears(current.getDataRetentionYears())
                .researchArchiveMonths(current.getResearchArchiveMonths())
                .calculationVersion(current.getCalculationVersion())
                .build();
            configService.updateSystemConfig(updated);
            return TerminalCommandResponseDTO.builder()
                .success(true)
                .output("Mode updated to: " + normalized)
                .data(updated)
                .build();
        }
        return TerminalCommandResponseDTO.builder()
            .success(false)
            .output("Unknown mode command. Use: mode or mode set <MODE>")
            .build();
    }

    private TerminalCommandResponseDTO handlePortfolio(List<String> args, Map<String, String> options) {
        if (args.isEmpty()) {
            return TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Portfolio command required. Example: portfolio status")
                .build();
        }
        String action = args.get(0).toLowerCase(Locale.US);
        return switch (action) {
            case "status" -> {
                PortfolioDTO portfolio = portfolioService.getPortfolioOverview();
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("dashboard")
                    .output(String.format("%s | Value: %s | PnL: %s (%s)",
                        portfolio.getName(),
                        valueOrNA(portfolio.getTotalMarketValue()),
                        valueOrNA(portfolio.getUnrealizedPnL()),
                        valueOrNA(portfolio.getReturnPercentage())))
                    .data(portfolio)
                    .build();
            }
            case "positions" -> {
                List<PositionResponseDTO> positions = portfolioService.listPositions();
                String output = positions.isEmpty()
                    ? "No active positions."
                    : positions.stream()
                        .map(pos -> String.format("%s | Qty %s | Px %s | PnL %s (%s)",
                            pos.getTicker(),
                            valueOrNA(pos.getQuantity()),
                            valueOrNA(pos.getCurrentPrice()),
                            valueOrNA(pos.getUnrealizedPnL()),
                            valueOrNA(pos.getReturnPercentage())))
                        .collect(Collectors.joining("\n"));
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("dashboard")
                    .output(output)
                    .data(positions)
                    .build();
            }
            case "performance" -> {
                PerformanceResponseDTO performance = portfolioService.getPerformance();
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("dashboard")
                    .output(String.format("Value: %s | PnL: %s | Return: %s | Positions: %s", 
                        valueOrNA(performance.getTotalValue()),
                        valueOrNA(performance.getUnrealizedPnL()),
                        valueOrNA(performance.getReturnPercentage()),
                        performance.getActivePositions()))
                    .data(performance)
                    .build();
            }
            case "add" -> {
                if (args.size() < 4) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: portfolio add <ticker> <qty> <price> [assetType] [exchange]")
                        .build();
                }
                String ticker = args.get(1).toUpperCase(Locale.US);
                BigDecimal qty = new BigDecimal(args.get(2));
                BigDecimal price = new BigDecimal(args.get(3));
                String assetType = args.size() > 4 ? args.get(4) : "STOCK";
                String exchange = args.size() > 5 ? args.get(5) : null;
                AddPositionRequestDTO request = AddPositionRequestDTO.builder()
                    .ticker(ticker)
                    .quantity(qty)
                    .price(price)
                    .assetType(assetType)
                    .exchange(exchange)
                    .build();
                PositionResponseDTO response = portfolioService.addPosition(request);
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("dashboard")
                    .output("Position added: " + response.getTicker())
                    .data(response)
                    .build();
            }
            case "sell" -> {
                if (args.size() < 4) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: portfolio sell <ticker> <qty> <price>")
                        .build();
                }
                SellPositionRequestDTO request = SellPositionRequestDTO.builder()
                    .ticker(args.get(1).toUpperCase(Locale.US))
                    .quantity(new BigDecimal(args.get(2)))
                    .price(new BigDecimal(args.get(3)))
                    .build();
                PositionResponseDTO response = portfolioService.sellPosition(request);
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("dashboard")
                    .output("Position sold: " + response.getTicker())
                    .data(response)
                    .build();
            }
            case "remove" -> {
                if (args.size() < 2) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: portfolio remove <ticker>")
                        .build();
                }
                portfolioService.removePosition(args.get(1).toUpperCase(Locale.US));
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("dashboard")
                    .output("Position removed: " + args.get(1).toUpperCase(Locale.US))
                    .build();
            }
            default -> TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Unknown portfolio command. Try: portfolio status")
                .build();
        };
    }

    private TerminalCommandResponseDTO handleRisk(List<String> args, Map<String, String> options) {
        if (args.isEmpty()) {
            return TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Risk command required. Example: risk summary")
                .build();
        }
        String action = args.get(0).toLowerCase(Locale.US);
        return switch (action) {
            case "summary" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("risk")
                .output("Risk summary loaded.")
                .data(riskService.getSummary())
                .build();
            case "stress" -> {
                StressTestRequestDTO request = new StressTestRequestDTO();
                request.setName(options.getOrDefault("name", "Terminal Stress Test"));
                request.setVolatilityMultiplier(toBigDecimal(options.get("vol")));
                request.setCorrelationShift(toBigDecimal(options.get("corr")));
                request.setLiquidityReductionPercent(toBigDecimal(options.get("liq")));
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("risk")
                    .output("Stress test completed.")
                    .data(riskService.runStressTest(request))
                    .build();
            }
            case "limits" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("risk")
                .output("Risk limits loaded.")
                .data(riskService.getRiskLimits())
                .build();
            case "exposure" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("risk")
                .output("Exposure creep loaded.")
                .data(riskService.getExposureCreepEvents())
                .build();
            case "drawdown" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("risk")
                .output("Drawdown attribution loaded.")
                .data(riskService.getDrawdownAttribution())
                .build();
            default -> TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Unknown risk command.")
                .build();
        };
    }

    private TerminalCommandResponseDTO handleResearch(List<String> args, Map<String, String> options) {
        if (args.isEmpty()) {
            return TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Research command required. Example: research list")
                .build();
        }
        String action = args.get(0).toLowerCase(Locale.US);
        return switch (action) {
            case "list" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("research")
                .output("Hypotheses loaded.")
                .data(researchService.listHypotheses())
                .build();
            case "get" -> {
                if (args.size() < 2) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: research get <id>")
                        .build();
                }
                Long id = Long.parseLong(args.get(1));
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("research")
                    .output("Hypothesis loaded.")
                    .data(researchService.getHypothesis(id))
                    .build();
            }
            case "create" -> {
                String name = options.get("name");
                if (name == null || name.isBlank()) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: research create --name <name> [--objective <text>]")
                        .build();
                }
                HypothesisDTO request = HypothesisDTO.builder()
                    .name(name)
                    .objective(options.get("objective"))
                    .status(null)
                    .confidence(parseInteger(options.get("confidence")))
                    .build();
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("research")
                    .output("Hypothesis created.")
                    .data(researchService.createHypothesis(request))
                    .build();
            }
            case "archive" -> {
                if (args.size() < 2) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: research archive <id>")
                        .build();
                }
                Long id = Long.parseLong(args.get(1));
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("research")
                    .output("Hypothesis archived.")
                    .data(researchService.archiveHypothesis(id))
                    .build();
            }
            default -> TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Unknown research command.")
                .build();
        };
    }

    private TerminalCommandResponseDTO handleJournal(List<String> args, Map<String, String> options) {
        if (args.isEmpty()) {
            return TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Journal command required. Example: journal list")
                .build();
        }
        String action = args.get(0).toLowerCase(Locale.US);
        return switch (action) {
            case "list" -> {
                int limit = parseInteger(options.get("limit"), 10);
                List<DecisionEntryDTO> entries = decisionJournalService.listEntries();
                String output = entries.stream()
                    .limit(limit)
                    .map(entry -> String.format("%s | %s %s | Outcome: %s",
                        entry.getTimestamp() == null ? "n/a" : entry.getTimestamp(),
                        entry.getActionType(),
                        entry.getSymbol(),
                        entry.getOutcome()))
                    .collect(Collectors.joining("\n"));
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("journal")
                    .output(output.isBlank() ? "No decision entries." : output)
                    .data(entries)
                    .build();
            }
            case "get" -> {
                if (args.size() < 2) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: journal get <id>")
                        .build();
                }
                Long id = Long.parseLong(args.get(1));
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("journal")
                    .output("Decision entry loaded.")
                    .data(decisionJournalService.getEntry(id))
                    .build();
            }
            case "add" -> {
                String symbol = options.get("symbol");
                String actionType = options.get("action");
                String intent = options.get("intent");
                if (symbol == null || actionType == null || intent == null) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: journal add --symbol <SYM> --action <BUY|SELL|ADJUST|RESEARCH_PROMOTION|MANUAL> --intent <text>")
                        .build();
                }
                DecisionEntryDTO request = DecisionEntryDTO.builder()
                    .symbol(symbol)
                    .actionType(DecisionEntry.ActionType.valueOf(actionType.toUpperCase(Locale.US)))
                    .intent(intent)
                    .timestamp(LocalDateTime.now())
                    .outcome(DecisionEntry.Outcome.PENDING)
                    .locked(true)
                    .build();
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("journal")
                    .output("Decision entry created.")
                    .data(decisionJournalService.createEntry(request))
                    .build();
            }
            default -> TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Unknown journal command.")
                .build();
        };
    }

    private TerminalCommandResponseDTO handleAgents(List<String> args, Map<String, String> options) {
        if (args.isEmpty()) {
            return TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Agents command required. Example: agents list")
                .build();
        }
        String action = args.get(0).toLowerCase(Locale.US);
        return switch (action) {
            case "list" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("agents")
                .output("Agent configs loaded.")
                .data(configService.listAgentConfigs())
                .build();
            case "arbitration" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("agents")
                .output("Arbitration summary loaded.")
                .data(agentService.getArbitrationSummary())
                .build();
            case "assessment" -> {
                if (args.size() < 2) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: agents assessment <RISK|ALPHA|DEVILS_ADVOCATE|BEHAVIORAL>")
                        .build();
                }
                AgentAssessment.AgentType type = AgentAssessment.AgentType.valueOf(args.get(1).toUpperCase(Locale.US));
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("agents")
                    .output("Assessment loaded.")
                    .data(agentService.getLatestAssessment(type))
                    .build();
            }
            default -> TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Unknown agents command.")
                .build();
        };
    }

    private TerminalCommandResponseDTO handleBehavior(List<String> args, Map<String, String> options) {
        if (args.isEmpty()) {
            return TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Behavior command required. Example: behavior patterns")
                .build();
        }
        String action = args.get(0).toLowerCase(Locale.US);
        return switch (action) {
            case "patterns" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("behavior")
                .output("Behavior patterns loaded.")
                .data(behaviorService.listPatterns())
                .build();
            case "metrics" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("behavior")
                .output("Behavior metrics loaded.")
                .data(behaviorService.listMetrics())
                .build();
            case "disagreements" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("behavior")
                .output("Agent disagreements loaded.")
                .data(behaviorService.listDisagreements())
                .build();
            default -> TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Unknown behavior command.")
                .build();
        };
    }

    private TerminalCommandResponseDTO handleMarket(List<String> args, Map<String, String> options) {
        if (args.isEmpty()) {
            return TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Market command required. Example: market sources")
                .build();
        }
        String action = args.get(0).toLowerCase(Locale.US);
        return switch (action) {
            case "sources" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("market")
                .output("Market data sources loaded.")
                .data(marketRealityService.listDataSources())
                .build();
            case "price" -> {
                if (args.size() < 2) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: market price <symbol>")
                        .build();
                }
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("market")
                    .output("Price confidence loaded.")
                    .data(marketRealityService.getPriceConfidence(args.get(1)))
                    .build();
            }
            case "executions" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("market")
                .output("Executions loaded.")
                .data(marketRealityService.listExecutions())
                .build();
            case "slippage" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("market")
                .output("Slippage report loaded.")
                .data(marketRealityService.getSlippageReport())
                .build();
            default -> TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Unknown market command.")
                .build();
        };
    }

    private TerminalCommandResponseDTO handleConfig(List<String> args, Map<String, String> options) {
        if (args.isEmpty() || "show".equalsIgnoreCase(args.get(0))) {
            SystemConfigDTO config = configService.getSystemConfig();
            return TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("config")
                .output("Config loaded.")
                .data(config)
                .build();
        }
        return TerminalCommandResponseDTO.builder()
            .success(false)
            .output("Unknown config command. Use: config show")
            .build();
    }

    private TerminalCommandResponseDTO handleNews(List<String> args, Map<String, String> options) {
        if (args.isEmpty()) {
            return TerminalCommandResponseDTO.builder()
                .success(false)
                .output("News command required. Example: news latest")
                .build();
        }
        String action = args.get(0).toLowerCase(Locale.US);
        return switch (action) {
            case "latest" -> TerminalCommandResponseDTO.builder()
                .success(true)
                .screen("news")
                .output("Latest news loaded.")
                .data(marketNewsService.getLatestNews())
                .build();
            case "recent" -> {
                int hours = parseInteger(options.get("hours"), 24);
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("news")
                    .output("Recent news loaded.")
                    .data(marketNewsService.getRecentNews(hours))
                    .build();
            }
            case "symbol" -> {
                if (args.size() < 2) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: news symbol <SYM>")
                        .build();
                }
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("news")
                    .output("News for " + args.get(1) + " loaded.")
                    .data(marketNewsService.getNewsBySymbol(args.get(1)))
                    .build();
            }
            case "reports" -> {
                if (args.size() < 2) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(true)
                        .screen("news")
                        .output("Latest reports loaded.")
                        .data(marketNewsService.getLatestReports())
                        .build();
                }
                yield TerminalCommandResponseDTO.builder()
                    .success(true)
                    .screen("news")
                    .output("Reports for " + args.get(1) + " loaded.")
                    .data(marketNewsService.getReportsBySymbol(args.get(1)))
                    .build();
            }
            case "fetch" -> {
                if (args.size() < 2) {
                    yield TerminalCommandResponseDTO.builder()
                        .success(false)
                        .output("Usage: news fetch <SYM> [--days 7] OR news fetch <SYM> --from YYYY-MM-DD --to YYYY-MM-DD")
                        .build();
                }
                String symbol = args.get(1);
                String from = options.get("from");
                String to = options.get("to");
                
                if (from != null && to != null) {
                    // Date range fetch
                    yield TerminalCommandResponseDTO.builder()
                        .success(true)
                        .screen("news")
                        .output("Fetched news from Finnhub for " + symbol + " (" + from + " to " + to + ")")
                        .data(marketNewsService.fetchNewsFromFinnhubByDateRange(symbol, from, to))
                        .build();
                } else {
                    // Recent days fetch
                    int days = parseInteger(options.get("days"), 7);
                    yield TerminalCommandResponseDTO.builder()
                        .success(true)
                        .screen("news")
                        .output("Fetched news from Finnhub for " + symbol + " (last " + days + " days)")
                        .data(marketNewsService.fetchAndStoreNewsFromFinnhub(symbol, days))
                        .build();
                }
            }
            default -> TerminalCommandResponseDTO.builder()
                .success(false)
                .output("Unknown news command.")
                .build();
        };
    }

    private ParsedCommand parse(String commandLine) {
        List<String> tokens = tokenize(commandLine);
        Map<String, String> options = new LinkedHashMap<>();
        List<String> args = new ArrayList<>();

        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (token.startsWith("--")) {
                String raw = token.substring(2);
                String key;
                String value;
                if (raw.contains("=")) {
                    String[] parts = raw.split("=", 2);
                    key = parts[0];
                    value = parts[1];
                } else if (i + 1 < tokens.size() && !tokens.get(i + 1).startsWith("--")) {
                    key = raw;
                    value = tokens.get(++i);
                } else {
                    key = raw;
                    value = "true";
                }
                options.put(key.toLowerCase(Locale.US), value);
            } else {
                args.add(token);
            }
        }

        return new ParsedCommand(args, options);
    }

    private List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuote = false;
        char quoteChar = '\0';

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (inQuote) {
                if (c == quoteChar) {
                    inQuote = false;
                } else {
                    current.append(c);
                }
            } else {
                if (c == '\'' || c == '"') {
                    inQuote = true;
                    quoteChar = c;
                } else if (Character.isWhitespace(c)) {
                    if (current.length() > 0) {
                        tokens.add(current.toString());
                        current.setLength(0);
                    }
                } else {
                    current.append(c);
                }
            }
        }
        if (current.length() > 0) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private String valueOrNA(BigDecimal value) {
        return value == null ? "n/a" : value.toPlainString();
    }

    private Integer parseInteger(String value) {
        return parseInteger(value, null);
    }

    private Integer parseInteger(String value, Integer fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return Integer.parseInt(value);
    }

    private BigDecimal toBigDecimal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return new BigDecimal(value);
    }

    private record ParsedCommand(List<String> args, Map<String, String> options) {
    }
}
