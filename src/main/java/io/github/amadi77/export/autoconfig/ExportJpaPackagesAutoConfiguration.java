package io.github.amadi77.export.autoconfig;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;

/**
 * Registers the {@code io.github.amadi77.export} package with Spring Boot's
 * {@code AutoConfigurationPackages} BEFORE JPA and Spring Data JPA auto-configuration runs,
 * so {@code ExportEntity} and {@code ExportRepository} are discovered automatically without
 * overriding the consuming application's own entities or repositories.
 */
@AutoConfiguration(before = {HibernateJpaAutoConfiguration.class, DataJpaRepositoriesAutoConfiguration.class})
@AutoConfigurationPackage(basePackages = "io.github.amadi77.export")
public class ExportJpaPackagesAutoConfiguration {
}
