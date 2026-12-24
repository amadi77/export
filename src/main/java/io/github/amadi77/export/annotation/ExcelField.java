package io.github.amadi77.export.annotation;

import io.github.amadi77.export.enums.ExportMapperType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ExcelField {
    String name() default "";

    boolean needMappers() default false;

    int order();

    ExportMapperType mapperType() default ExportMapperType.NONE;
}
