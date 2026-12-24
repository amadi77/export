package io.github.amadi77.export.autoconfig;

import io.github.amadi77.export.controller.ExportController;
import io.github.amadi77.export.repository.ExportRepository;
import io.github.amadi77.export.security.CurrentUserProvider;
import io.github.amadi77.export.security.DefaultCurrentUserProvider;
import io.github.amadi77.export.storage.FileResponse;
import io.github.amadi77.export.storage.IFileService;
import io.github.amadi77.export.storage.LocalFileStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ExportAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ExportAutoConfiguration.class))
            .withBean(ExportRepository.class, () -> mock(ExportRepository.class));

    @Test
    void registersDefaultBeansOutOfTheBox() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(IFileService.class);
            assertThat(context.getBean(IFileService.class)).isInstanceOf(LocalFileStorageService.class);
            assertThat(context.getBean(CurrentUserProvider.class)).isInstanceOf(DefaultCurrentUserProvider.class);
            assertThat(context).hasSingleBean(ExportController.class);
            assertThat(context.getBean("exportTaskExecutor", Executor.class))
                    .isInstanceOf(ThreadPoolTaskExecutor.class);
        });
    }

    @Test
    void customFileServiceAndUserProviderOverrideDefaults() {
        IFileService customStorage = new IFileService() {
            @Override
            public FileResponse upload(File file) {
                return new FileResponse("custom-key");
            }

            @Override
            public InputStream download(String fileName) {
                return new ByteArrayInputStream(new byte[0]);
            }
        };
        CurrentUserProvider customUser = () -> "user-42";

        contextRunner
                .withBean(IFileService.class, () -> customStorage)
                .withBean(CurrentUserProvider.class, () -> customUser)
                .run(context -> {
                    assertThat(context.getBean(IFileService.class)).isSameAs(customStorage);
                    assertThat(context.getBean(CurrentUserProvider.class)).isSameAs(customUser);
                });
    }

    @Test
    void webAndAsyncCanBeDisabledViaProperties() {
        contextRunner
                .withPropertyValues(
                        "export.web.enabled=false",
                        "export.async.enabled=false",
                        "export.default-user-id=batch-bot"
                )
                .run(context -> {
                    assertThat(context).doesNotHaveBean(ExportController.class);
                    assertThat(context.getBean("exportTaskExecutor", Executor.class))
                            .isInstanceOf(SyncTaskExecutor.class);
                    assertThat(context.getBean(CurrentUserProvider.class).getCurrentUserId())
                            .isEqualTo("batch-bot");
                });
    }
}
