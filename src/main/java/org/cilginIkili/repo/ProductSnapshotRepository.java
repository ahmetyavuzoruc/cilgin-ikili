package org.cilginIkili.repo;

import org.cilginIkili.domain.ProductSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface ProductSnapshotRepository extends JpaRepository<ProductSnapshot, Long> {

    List<ProductSnapshot> findTop500ByCategoryCodeOrderBySeenAtDesc(String categoryCode);

    List<ProductSnapshot> findBySeenAtAfter(Instant after);

    boolean existsByCategoryCodeAndEanAndSeenAtAfter(String categoryCode, String ean, Instant after);

}
