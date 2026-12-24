package io.github.amadi77.export.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PageQueryParams {
    private Integer pageNumber = 0;
    private Integer pageSize = 500;
    private SortOrder sort;
    private Set<String> sortKey;
}
