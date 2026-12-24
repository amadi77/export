package io.github.amadi77.export.util;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import io.github.amadi77.export.model.GroupData;
import io.github.amadi77.export.model.Groupable;
import io.github.amadi77.export.model.GroupableFilter;
import io.github.amadi77.export.model.NestedItemPageImpl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GroupDataUtil {

    private GroupDataUtil() {
    }

    public static <T extends Groupable, F extends GroupableFilter> PageImpl<GroupData<T>> groupFromPageSet(
            Page<T> page,
            F filter
    ) {
        return groupFromPageMap(page, filter);
    }

    public static <T extends Groupable, F extends GroupableFilter> PageImpl<GroupData<T>> groupFromPageMap(
            Page<T> page,
            F filter
    ) {
        List<T> content = page.getContent();
        Map<String, GroupData<T>> grouped = new LinkedHashMap<>();

        for (T item : content) {
            String key = item.getKey(filter);
            GroupData<T> group = grouped.computeIfAbsent(key, k -> {
                GroupData<T> newGroup = new GroupData<>(k, item.getGroupValue());
                Map<String, Object> exportVal = item.getExportValue(filter);
                newGroup.setExportObject(exportVal != null ? exportVal : Map.of());
                return newGroup;
            });
            group.getItems().add(item);
        }

        return new NestedItemPageImpl<>(
                new ArrayList<>(grouped.values()),
                page.getPageable(),
                page.getTotalElements(),
                content.size()
        );
    }
}
