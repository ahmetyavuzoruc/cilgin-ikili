package org.cilginIkili.service;

import org.cilginIkili.repo.ProductSnapshotRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class ShortlistService {

    private final ProductSnapshotRepository repo;
    private final ScoringService scoring;

    public ShortlistService(ProductSnapshotRepository repo, ScoringService scoring) {
        this.repo = repo;
        this.scoring = scoring;
    }

    public List<ShortlistItem> shortlist(String categoryCode, int limit) {
        var latest = repo.findTop500ByCategoryCodeOrderBySeenAtDesc(categoryCode);

        return latest.stream()
                .map(p -> new ShortlistItem(
                        p.getCategoryCode(),
                        p.getEan(),
                        p.getTitle(),
                        p.getBrand(),
                        p.getPrice(),
                        p.getRating(),
                        p.getReviewCount(),
                        scoring.score(p)
                ))
                .sorted(Comparator.comparingDouble(ShortlistItem::score).reversed())
                .limit(limit)
                .toList();
    }

    public record ShortlistItem(
            String categoryCode,
            String ean,
            String title,
            String brand,
            java.math.BigDecimal price,
            Double rating,
            Integer reviewCount,
            double score
    ) {}
}
