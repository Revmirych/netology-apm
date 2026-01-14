package ru.netology.parser.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.netology.parser.service.DiagnosticService;
import ru.netology.parser.service.PerformanceAnalysisService;
import ru.netology.parser.service.PerformanceDegradationService;

@RestController
@RequestMapping("/monitoring")
public class MonitoringController {

    private final PerformanceAnalysisService performanceAnalysisService;
    private final PerformanceDegradationService performanceDegradationService;
    private final DiagnosticService diagnosticService;

    @Autowired
    public MonitoringController(PerformanceAnalysisService performanceAnalysisService,
                               PerformanceDegradationService performanceDegradationService,
                               DiagnosticService diagnosticService) {
        this.performanceAnalysisService = performanceAnalysisService;
        this.performanceDegradationService = performanceDegradationService;
        this.diagnosticService = diagnosticService;
    }

    @GetMapping("/performance-analysis")
    public String performPerformanceAnalysis() {
        performanceAnalysisService.performFullPerformanceAnalysis();
        return "Performance analysis completed. Check logs for details.";
    }

    @GetMapping("/performance-degradation-analysis")
    public String performPerformanceDegradationAnalysis() {
        performanceDegradationService.performFullPerformanceDegradationAnalysis();
        return "Performance degradation analysis completed. Check logs for details.";
    }

    @GetMapping("/apply-optimizations")
    public String applyAllOptimizations() {
        performanceDegradationService.applyAllPerformanceOptimizations();
        return "All performance optimizations applied.";
    }

    @GetMapping("/gc-analysis")
    public String performGCAnalysis() {
        performanceAnalysisService.performParsingImpactAnalysis();
        return "GC analysis completed. Check logs for details.";
    }

    @GetMapping("/thread-dump")
    public String createThreadDump() {
        diagnosticService.createThreadDump();
        return "Thread dump completed. Check logs for details.";
    }

    @GetMapping("/analyze-threads")
    public String analyzeThreadState() {
        diagnosticService.analyzeThreadState();
        return "Thread analysis completed. Check logs for details.";
    }

    @GetMapping("/heap-dump")
    public String createHeapDump() {
        String heapDumpPath = diagnosticService.createHeapDump();
        return "Heap dump command issued. File would be saved as: " + heapDumpPath;
    }

    @GetMapping("/diagnostic-report")
    public String createDiagnosticReport() {
        diagnosticService.createPerformanceReport();
        return "Diagnostic report completed. Check logs for details.";
    }
}
