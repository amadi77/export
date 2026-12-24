package io.github.amadi77.export.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class GroupData<T> {
    private String key;
    private Map<String, Object> keyObject;
    private List<T> items = new LinkedList<>();

    @JsonIgnore
    private Map<String, Object> exportObject = Map.of();

    public GroupData(String key, Map<String, Object> keyObject) {
        this.key = key;
        this.keyObject = keyObject;
        this.items = new LinkedList<>();
        this.exportObject = Map.of();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GroupData<?> groupData = (GroupData<?>) o;
        return Objects.equals(key, groupData.key);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(key);
    }
}
