package ECom.ec_proj.stats;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
public class SalesStatsController {

    private final SalesStatsService service;

    public SalesStatsController(SalesStatsService service) {
        this.service = service;
    }

    /** GET /api/admin/stats?from=2026-01-01&to=2026-01-31 (default: the last 30 days). */
    @GetMapping("/api/admin/stats")
    public SalesStatsResponse stats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        return service.stats(start, end);
    }
}
