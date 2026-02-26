package org.cilginIkili.web;

import org.cilginIkili.service.IngestService;
import org.cilginIkili.service.ShortlistService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ShortlistController {

    private final IngestService ingest;
    private final ShortlistService shortlist;

    @Value("${app.shortlist.defaultLimit:10}")
    private int defaultLimit;

    public ShortlistController(IngestService ingest, ShortlistService shortlist) {
        this.ingest = ingest;
        this.shortlist = shortlist;
    }

    @PostMapping("/ingest/{categoryCode}")
    public Map<String, Object> ingest(@PathVariable String categoryCode,
                                      @RequestParam(defaultValue = "200") int fetchLimit) {
        int ingested = ingest.ingestCategory(categoryCode, fetchLimit);
        return Map.of("categoryCode", categoryCode, "ingested", ingested);
    }

    @GetMapping("/shortlist/{categoryCode}")
    public Object shortlist(@PathVariable String categoryCode,
                            @RequestParam(required = false) Integer limit) {
        int l = (limit == null ? defaultLimit : limit);
        return shortlist.shortlist(categoryCode, l);
    }
}
