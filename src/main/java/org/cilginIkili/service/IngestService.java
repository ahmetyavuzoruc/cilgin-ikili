package org.cilginIkili.service;

import org.cilginIkili.domain.ProductSnapshot;
import org.cilginIkili.integration.BolCatalogClient;
import org.cilginIkili.repo.ProductSnapshotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
public class IngestService {

    private final BolCatalogClient client;
    private final ProductSnapshotRepository repo;

    public IngestService(BolCatalogClient client, ProductSnapshotRepository repo) {
        this.client = client;
        this.repo = repo;
    }

    @Transactional
    public int ingestCategory(String categoryCode, int limit) {

        var items = client.fetchTopProductsForCategory(categoryCode, limit);

        Instant cutoff = Instant.now().minus(Duration.ofHours(12));
        int saved = 0;

        for (var p : items) {

            // EAN yoksa skip
            if (p.ean() == null || p.ean().isBlank()) continue;

            // Son 12 saatte aynı EAN yazıldıysa tekrar yazma
            boolean exists = repo.existsByCategoryCodeAndEanAndSeenAtAfter(categoryCode, p.ean(), cutoff);
            if (exists) continue;

            repo.save(new ProductSnapshot(
                    categoryCode,
                    p.ean(),
                    p.title() == null ? "" : p.title(),
                    p.brand(),
                    p.price(),
                    p.rating(),
                    p.reviewCount()
            ));

            saved++;
        }

        return saved;
    }

}
