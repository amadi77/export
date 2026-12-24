package io.github.amadi77.export.model;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

public class NestedItemPageImpl<T> extends PageImpl<T> {
    private final long totalCount;
    private final int numberOfElements;

    public NestedItemPageImpl(List<T> content, Pageable pageable, long total, int numberOfElements) {
        super(content, pageable, total);
        this.totalCount = total;
        this.numberOfElements = numberOfElements;
    }

    @Override
    public long getTotalElements() {
        return totalCount;
    }

    @Override
    public int getNumberOfElements() {
        return numberOfElements;
    }
}
