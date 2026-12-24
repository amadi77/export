package io.github.amadi77.export.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.Map;

public interface Groupable {

    @JsonIgnore
    <F extends GroupableFilter> String getKey(F filter);

    @JsonIgnore
    Map<String, Object> getGroupValue();

    @JsonIgnore
    default <F extends GroupableFilter> Map<String, Object> getExportValue(F filter) {
        return getGroupValue();
    }
}
