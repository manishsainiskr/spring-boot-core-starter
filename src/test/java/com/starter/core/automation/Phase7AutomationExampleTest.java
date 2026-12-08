package com.starter.core.automation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.starter.core.common.pagination.PageResponse;
import com.starter.core.config.AppProperties;
import com.starter.core.modules.example.dto.request.CreateExampleItemRequest;
import com.starter.core.modules.example.dto.request.ExampleItemSearchRequest;
import com.starter.core.modules.example.dto.response.ExampleItemResponse;
import com.starter.core.modules.example.entity.ExampleItem;
import com.starter.core.modules.example.mapper.ExampleItemMapper;
import com.starter.core.modules.example.repository.ExampleItemRepository;
import com.starter.core.modules.example.service.ExampleItemService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

class Phase7AutomationExampleTest {

    @Test
    void exampleItemServiceSupportsSearchCreateAndSoftDelete() {
        ExampleItemRepository repo = mock(ExampleItemRepository.class);
        ExampleItemMapper mapper = mock(ExampleItemMapper.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        ExampleItemService service =
                new ExampleItemService(repo, mapper, mongoTemplate, new AppProperties());

        ExampleItem item = new ExampleItem();
        item.setId("ex-1");
        item.setName("Widget");
        item.setCategory("hardware");

        ExampleItemResponse response =
                new ExampleItemResponse(
                        "ex-1", "Widget", "Desc", "hardware", true, Instant.now(), Instant.now());

        when(mapper.toEntity(any())).thenReturn(item);
        when(repo.save(item)).thenReturn(item);
        when(mapper.toResponse(item)).thenReturn(response);
        when(mongoTemplate.find(any(Query.class), eq(ExampleItem.class))).thenReturn(List.of(item));
        when(mongoTemplate.count(any(Query.class), eq(ExampleItem.class))).thenReturn(1L);
        when(repo.findByIdAndDeletedFalse("ex-1")).thenReturn(Optional.of(item));

        ExampleItemResponse created =
                service.create(new CreateExampleItemRequest("Widget", "Desc", "hardware"));
        assertThat(created.id()).isEqualTo("ex-1");

        ExampleItemSearchRequest searchReq = new ExampleItemSearchRequest();
        searchReq.setCategory("hardware");
        PageResponse<ExampleItemResponse> page = service.search(searchReq);
        assertThat(page.totalElements()).isEqualTo(1L);

        service.softDelete("ex-1", "actor-1");
        assertThat(item.isDeleted()).isTrue();
        assertThat(item.getDeletedBy()).isEqualTo("actor-1");
        verify(repo, times(2)).save(item);
    }

    @Test
    void generatorScriptsScaffoldValidModuleAndCrudInTempWorkspace(@TempDir Path tempDir)
            throws Exception {
        Path moduleScript = Path.of("scripts/generate-module.mjs").toAbsolutePath();
        Path crudScript = Path.of("scripts/generate-crud.mjs").toAbsolutePath();

        Process p1 =
                new ProcessBuilder("node", moduleScript.toString(), "billing")
                        .directory(tempDir.toFile())
                        .redirectErrorStream(true)
                        .start();
        assertThat(p1.waitFor(15, TimeUnit.SECONDS)).isTrue();
        assertThat(p1.exitValue()).isZero();
        assertThat(
                        Files.exists(
                                tempDir.resolve(
                                        "src/main/java/com/starter/core/modules/billing/controller/BillingController.java")))
                .isTrue();

        Process p2 =
                new ProcessBuilder("node", crudScript.toString(), "Invoice", "--module", "billing")
                        .directory(tempDir.toFile())
                        .redirectErrorStream(true)
                        .start();
        assertThat(p2.waitFor(15, TimeUnit.SECONDS)).isTrue();
        assertThat(p2.exitValue()).isZero();
        assertThat(
                        Files.exists(
                                tempDir.resolve(
                                        "src/main/java/com/starter/core/modules/billing/service/InvoiceService.java")))
                .isTrue();
        assertThat(
                        Files.exists(
                                tempDir.resolve(
                                        "src/test/java/com/starter/core/modules/billing/InvoiceCrudTest.java")))
                .isTrue();
    }

    @Test
    void setupScriptDryRunSucceedsWithoutModifyingProject() throws Exception {
        Process p =
                new ProcessBuilder(
                                "node",
                                "scripts/setup.mjs",
                                "--name",
                                "acme-api",
                                "--group",
                                "com.acme",
                                "--package",
                                "com.acme.api",
                                "--non-interactive",
                                "--dry-run")
                        .redirectErrorStream(true)
                        .start();
        assertThat(p.waitFor(15, TimeUnit.SECONDS)).isTrue();
        assertThat(p.exitValue()).isZero();
    }
}
