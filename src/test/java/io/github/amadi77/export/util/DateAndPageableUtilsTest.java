package io.github.amadi77.export.util;

import io.github.amadi77.export.model.PageQueryParams;
import io.github.amadi77.export.model.SortOrder;
import io.github.amadi77.export.util.date.DateTimeMapper;
import io.github.amadi77.export.util.date.PersianDateUtil;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DateAndPageableUtilsTest {

    @Test
    void persianDateAndDayOfWeekConversionsWork() {
        String persian = DateTimeMapper.convertLocalDateToPersianDateStrWithDelimiter(
                LocalDate.of(2025, 3, 21), "/"
        );
        assertThat(persian).isEqualTo("1404/01/01");
        assertThat(PersianDateUtil.getPersianDayOfWeekString(1)).isEqualTo("شنبه");
    }

    @Test
    void pageableUtilsAppliesSafeDefaultsAndSorting() {
        Pageable defaultPage = PageableUtils.toPageable(null);
        assertThat(defaultPage.getPageNumber()).isZero();
        assertThat(defaultPage.getPageSize()).isEqualTo(500);
        assertThat(defaultPage.getSort().isUnsorted()).isTrue();

        PageQueryParams invalid = new PageQueryParams(-2, 0, null, null);
        Pageable sanitized = PageableUtils.toPageable(invalid);
        assertThat(sanitized.getPageNumber()).isZero();
        assertThat(sanitized.getPageSize()).isEqualTo(500);

        PageQueryParams sortedParams = new PageQueryParams(
                2, 25, SortOrder.DESC, new LinkedHashSet<>(List.of("created", "name"))
        );
        Pageable sorted = PageableUtils.toPageable(sortedParams);
        assertThat(sorted.getPageNumber()).isEqualTo(2);
        assertThat(sorted.getPageSize()).isEqualTo(25);
        assertThat(sorted.getSort().getOrderFor("created").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(sorted.getSort().getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.DESC);
    }
}
