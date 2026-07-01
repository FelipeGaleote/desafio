package com.graintransport.scaleweighing.weighing;

import com.graintransport.scaleweighing.common.dto.ReportFilter;
import org.springframework.data.jpa.domain.Specification;

import java.time.ZoneOffset;

public final class WeighingSpecifications {

    private WeighingSpecifications() {
    }

    public static Specification<Weighing> fromFilter(ReportFilter filter) {
        return Specification
                .where(branchEquals(filter))
                .and(truckEquals(filter))
                .and(grainTypeEquals(filter))
                .and(dataHoraGreaterOrEqual(filter))
                .and(dataHoraLessOrEqual(filter));
    }

    private static Specification<Weighing> branchEquals(ReportFilter filter) {
        return (root, query, cb) -> filter.branchId() == null
                ? null
                : cb.equal(root.get("branch").get("id"), filter.branchId());
    }

    private static Specification<Weighing> truckEquals(ReportFilter filter) {
        return (root, query, cb) -> filter.truckId() == null
                ? null
                : cb.equal(root.get("truck").get("id"), filter.truckId());
    }

    private static Specification<Weighing> grainTypeEquals(ReportFilter filter) {
        return (root, query, cb) -> filter.grainTypeId() == null
                ? null
                : cb.equal(root.get("grainType").get("id"), filter.grainTypeId());
    }

    private static Specification<Weighing> dataHoraGreaterOrEqual(ReportFilter filter) {
        return (root, query, cb) -> filter.dateFrom() == null
                ? null
                : cb.greaterThanOrEqualTo(root.get("weighingTimestamp"), filter.dateFrom().atStartOfDay().toInstant(ZoneOffset.UTC));
    }

    private static Specification<Weighing> dataHoraLessOrEqual(ReportFilter filter) {
        return (root, query, cb) -> filter.dateTo() == null
                ? null
                : cb.lessThanOrEqualTo(root.get("weighingTimestamp"), filter.dateTo().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));
    }
}
