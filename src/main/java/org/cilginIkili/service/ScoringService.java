package org.cilginIkili.service;

import org.cilginIkili.domain.ProductSnapshot;
import org.springframework.stereotype.Service;

@Service
public class ScoringService {

    public double score(ProductSnapshot p) {
        double rating = p.getRating() == null ? 0.0 : p.getRating();
        int reviews = p.getReviewCount() == null ? 0 : p.getReviewCount();
        double price = p.getPrice() == null ? 0.0 : p.getPrice().doubleValue();

        double pricePenalty = (p.getPrice() == null) ? 1.0 : 0.0;

        double reviewPenalty = Math.log10(1 + reviews);

        return (rating * 2.0) - (reviewPenalty * 1.2) - pricePenalty;
    }
}
