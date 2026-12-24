package io.github.amadi77.export.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.util.CollectionUtils;
import io.github.amadi77.export.model.PageQueryParams;

import java.util.Objects;

public final class PageableUtils {

    private PageableUtils() {
    }

    public static Pageable toPageable(PageQueryParams params) {
        if (params == null) {
            return PageRequest.of(0, 500);
        }
        int pageNumber = params.getPageNumber() != null && params.getPageNumber() >= 0 ? params.getPageNumber() : 0;
        int pageSize = params.getPageSize() != null && params.getPageSize() > 0 ? params.getPageSize() : 500;

        if (!CollectionUtils.isEmpty(params.getSortKey()) && Objects.nonNull(params.getSort())) {
            String[] keys = params.getSortKey().toArray(new String[0]);
            return PageRequest.of(
                    pageNumber,
                    pageSize,
                    Sort.Direction.fromString(params.getSort().name()),
                    keys
            );
        }
        return PageRequest.of(pageNumber, pageSize);
    }
}
