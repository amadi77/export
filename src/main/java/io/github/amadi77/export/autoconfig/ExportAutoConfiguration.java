package io.github.amadi77.export.autoconfig;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import io.github.amadi77.export.controller.ExportController;
import io.github.amadi77.export.repository.ExportRepository;
import io.github.amadi77.export.security.CurrentUserProvider;
import io.github.amadi77.export.security.DefaultCurrentUserProvider;
import io.github.amadi77.export.service.ExportService;
import io.github.amadi77.export.service.export.ExcelToPdfService;
import io.github.amadi77.export.service.export.ExportGenerator;
import io.github.amadi77.export.storage.IFileService;
import io.github.amadi77.export.storage.LocalFileStorageService;

import java.util.concurrent.Executor;

@AutoConfiguration(after = DataJpaRepositoriesAutoConfiguration.class)
@EnableConfigurationProperties(ExportProperties.class)
public class ExportAutoConfiguration {

    @Configuration(proxyBeanMethods = false)
    @EnableAsync
    @ConditionalOnProperty(prefix = "export.async", name = "enabled", havingValue = "true", matchIfMissing = true)
    static class ExportAsyncConfiguration {
    }

    @Bean(name = "exportTaskExecutor")
    @ConditionalOnMissingBean(name = "exportTaskExecutor")
    public Executor exportTaskExecutor(ExportProperties properties) {
        if (!properties.getAsync().isEnabled()) {
            return new SyncTaskExecutor();
        }
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(properties.getAsync().getCorePoolSize());
        executor.setMaxPoolSize(properties.getAsync().getMaxPoolSize());
        executor.setQueueCapacity(properties.getAsync().getQueueCapacity());
        executor.setThreadNamePrefix(properties.getAsync().getThreadNamePrefix());
        executor.initialize();
        return executor;
    }

    @Bean
    @ConditionalOnMissingBean(IFileService.class)
    public IFileService exportFileService(ExportProperties properties) {
        return new LocalFileStorageService(properties.getStorage().getLocalPath());
    }

    @Bean
    @ConditionalOnMissingBean(CurrentUserProvider.class)
    public CurrentUserProvider exportCurrentUserProvider(ExportProperties properties) {
        return new DefaultCurrentUserProvider(properties.getDefaultUserId());
    }

    @Bean
    @ConditionalOnMissingBean(ExcelToPdfService.class)
    public ExcelToPdfService excelToPdfService(ExportProperties properties) {
        return new ExcelToPdfService(properties.getPdf());
    }

    @Bean
    @ConditionalOnMissingBean(ExportGenerator.class)
    public ExportGenerator exportGenerator(
            IFileService fileService,
            ExportRepository exportRepository,
            ExcelToPdfService excelToPdfService,
            CurrentUserProvider currentUserProvider,
            ExportProperties properties
    ) {
        return new ExportGenerator(fileService, exportRepository, excelToPdfService, currentUserProvider, properties);
    }

    @Bean
    @ConditionalOnMissingBean(ExportService.class)
    public ExportService exportService(
            ExportRepository exportRepository,
            ExportGenerator exportGenerator,
            CurrentUserProvider currentUserProvider
    ) {
        return new ExportService(exportRepository, exportGenerator, currentUserProvider);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication
    @ConditionalOnProperty(prefix = "export.web", name = "enabled", havingValue = "true", matchIfMissing = true)
    static class ExportWebConfiguration {

        @Bean
        @ConditionalOnMissingBean(ExportController.class)
        public ExportController exportController(ExportService exportService) {
            return new ExportController(exportService);
        }
    }
}
