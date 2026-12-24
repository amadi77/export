package io.github.amadi77.export.repository;

import org.springframework.data.jpa.domain.Specification;
import io.github.amadi77.export.entity.ExportEntity;
import io.github.amadi77.export.enums.ExportStatus;
import io.github.amadi77.export.model.ExportQueryModel;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public final class ExportSpecification {

    private ExportSpecification() {
    }

    public static Specification<ExportEntity> byQueryModel(String userId, ExportQueryModel queryModel) {
        if (queryModel == null) {
            return Specification.where(isUserId(userId));
        }
        return Specification
                .where(isReportNameLike(queryModel.getReportName()))
                .and(isNameLike(queryModel.getName()))
                .and(isModuleName(queryModel.getModuleName()))
                .and(isStatusIn(queryModel.getStatusList()))
                .and(isCreatedGreaterThanOrEqual(queryModel.getFrom()))
                .and(isCreatedLessThanOrEqual(queryModel.getTo()))
                .and(isUserId(userId));
    }

    public static Specification<ExportEntity> isUserId(String userId) {
        return (root, query, cb) -> {
            if (Objects.isNull(userId)) return cb.conjunction();
            return cb.equal(root.get("userId"), userId);
        };
    }

    public static Specification<ExportEntity> isReportNameLike(String reportName) {
        return (root, query, cb) -> {
            if (Objects.isNull(reportName) || reportName.isBlank()) return cb.conjunction();
            return cb.like(root.get("reportName"), "%" + reportName + "%");
        };
    }

    public static Specification<ExportEntity> isNameLike(String name) {
        return (root, query, cb) -> {
            if (Objects.isNull(name) || name.isBlank()) return cb.conjunction();
            return cb.like(root.get("name"), "%" + name + "%");
        };
    }

    public static Specification<ExportEntity> isModuleName(String moduleName) {
        return (root, query, cb) -> {
            if (Objects.isNull(moduleName) || moduleName.isBlank()) return cb.conjunction();
            return cb.equal(root.get("moduleName"), moduleName);
        };
    }

    public static Specification<ExportEntity> isStatusIn(List<ExportStatus> statusList) {
        return (root, query, cb) -> {
            if (Objects.isNull(statusList) || statusList.isEmpty()) return cb.conjunction();
            return root.get("status").in(statusList);
        };
    }

    public static Specification<ExportEntity> isCreatedGreaterThanOrEqual(LocalDateTime from) {
        return (root, query, cb) -> {
            if (Objects.isNull(from)) return cb.conjunction();
            return cb.greaterThanOrEqualTo(root.get("created"), from);
        };
    }

    public static Specification<ExportEntity> isCreatedLessThanOrEqual(LocalDateTime to) {
        return (root, query, cb) -> {
            if (Objects.isNull(to)) return cb.conjunction();
            return cb.lessThanOrEqualTo(root.get("created"), to);
        };
    }
}
