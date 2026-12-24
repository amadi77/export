package io.github.amadi77.export.service.export;

import io.github.amadi77.export.annotation.ExcelField;

import java.lang.reflect.Field;

public record ExcelFieldMapping(ExcelField annotation, Field field) {
}
