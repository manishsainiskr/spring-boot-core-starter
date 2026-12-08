#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';

const ROOT_DIR = path.resolve(process.cwd());

function parseArgs(argv) {
  const positional = [];
  const flags = {};
  for (let i = 0; i < argv.length; i += 1) {
    const token = argv[i];
    if (token.startsWith('--')) {
      const key = token.slice(2);
      const next = argv[i + 1];
      if (!next || next.startsWith('--')) {
        flags[key] = true;
      } else {
        flags[key] = next;
        i += 1;
      }
    } else {
      positional.push(token);
    }
  }
  return { positional, flags };
}

function writeSafe(relPath, content) {
  const resolved = path.resolve(ROOT_DIR, relPath);
  if (!resolved.startsWith(ROOT_DIR + path.sep)) {
    throw new Error(`Path traversal blocked: ${relPath}`);
  }
  fs.mkdirSync(path.dirname(resolved), { recursive: true });
  fs.writeFileSync(resolved, content, 'utf8');
}

function main() {
  const { positional, flags } = parseArgs(process.argv.slice(2));
  const entityName = positional[0];
  if (!entityName || !/^[A-Z][a-zA-Z0-9]{1,40}$/.test(entityName)) {
    console.error('Usage: node scripts/generate-crud.mjs <PascalCaseEntity> [--module <name>] [--base-package com.starter.core]');
    process.exit(1);
  }

  const moduleName = (flags.module || entityName.toLowerCase()).replace(/[^a-z0-9]/g, '');
  const routeSlug = entityName
    .replace(/([a-z0-9])([A-Z])/g, '$1-$2')
    .toLowerCase();
  const basePackage = flags['base-package'] || 'com.starter.core';
  const pkgPath = basePackage.replace(/\./g, '/');
  const modPkg = `${basePackage}.modules.${moduleName}`;
  const baseSrc = `src/main/java/${pkgPath}/modules/${moduleName}`;
  const baseTest = `src/test/java/${pkgPath}/modules/${moduleName}`;

  writeSafe(
    `${baseSrc}/entity/${entityName}.java`,
    `package ${modPkg}.entity;\n\nimport ${basePackage}.infrastructure.mongodb.BaseDocument;\nimport ${basePackage}.infrastructure.mongodb.SoftDeletable;\nimport java.time.Instant;\nimport lombok.Getter;\nimport lombok.Setter;\nimport org.springframework.data.mongodb.core.mapping.Document;\n\n@Getter\n@Setter\n@Document(collection = "${moduleName}_items")\npublic class ${entityName} extends BaseDocument implements SoftDeletable {\n\n    private String name;\n    private String description;\n    private boolean deleted = false;\n    private Instant deletedAt;\n    private String deletedBy;\n}\n`,
  );

  writeSafe(
    `${baseSrc}/repository/${entityName}Repository.java`,
    `package ${modPkg}.repository;\n\nimport ${modPkg}.entity.${entityName};\nimport java.util.Optional;\nimport org.springframework.data.mongodb.repository.MongoRepository;\n\npublic interface ${entityName}Repository extends MongoRepository<${entityName}, String> {\n    Optional<${entityName}> findByIdAndDeletedFalse(String id);\n}\n`,
  );

  writeSafe(
    `${baseSrc}/dto/request/Create${entityName}Request.java`,
    `package ${modPkg}.dto.request;\n\nimport jakarta.validation.constraints.NotBlank;\nimport jakarta.validation.constraints.Size;\n\npublic record Create${entityName}Request(@NotBlank @Size(min = 2, max = 120) String name, @Size(max = 500) String description) {}\n`,
  );

  writeSafe(
    `${baseSrc}/dto/request/Update${entityName}Request.java`,
    `package ${modPkg}.dto.request;\n\nimport jakarta.validation.constraints.Size;\n\npublic record Update${entityName}Request(@Size(min = 2, max = 120) String name, @Size(max = 500) String description) {}\n`,
  );

  writeSafe(
    `${baseSrc}/dto/response/${entityName}Response.java`,
    `package ${modPkg}.dto.response;\n\nimport java.time.Instant;\n\npublic record ${entityName}Response(String id, String name, String description, Instant createdAt, Instant updatedAt) {}\n`,
  );

  writeSafe(
    `${baseSrc}/mapper/${entityName}Mapper.java`,
    `package ${modPkg}.mapper;\n\nimport ${modPkg}.dto.request.Create${entityName}Request;\nimport ${modPkg}.dto.request.Update${entityName}Request;\nimport ${modPkg}.dto.response.${entityName}Response;\nimport ${modPkg}.entity.${entityName};\nimport org.mapstruct.BeanMapping;\nimport org.mapstruct.Mapper;\nimport org.mapstruct.MappingTarget;\nimport org.mapstruct.NullValuePropertyMappingStrategy;\n\n@Mapper(componentModel = "spring")\npublic interface ${entityName}Mapper {\n    ${entityName} toEntity(Create${entityName}Request request);\n\n    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)\n    void updateEntity(Update${entityName}Request request, @MappingTarget ${entityName} entity);\n\n    ${entityName}Response toResponse(${entityName} entity);\n}\n`,
  );

  writeSafe(
    `${baseSrc}/service/${entityName}Service.java`,
    `package ${modPkg}.service;\n\nimport ${basePackage}.common.exception.ResourceNotFoundException;\nimport ${basePackage}.common.pagination.PageRequestDto;\nimport ${basePackage}.common.pagination.PageResponse;\nimport ${basePackage}.config.AppProperties;\nimport ${modPkg}.dto.request.Create${entityName}Request;\nimport ${modPkg}.dto.request.Update${entityName}Request;\nimport ${modPkg}.dto.response.${entityName}Response;\nimport ${modPkg}.entity.${entityName};\nimport ${modPkg}.mapper.${entityName}Mapper;\nimport ${modPkg}.repository.${entityName}Repository;\nimport java.time.Instant;\nimport java.util.List;\nimport java.util.Set;\nimport lombok.RequiredArgsConstructor;\nimport org.springframework.data.domain.PageImpl;\nimport org.springframework.data.domain.Pageable;\nimport org.springframework.data.mongodb.core.MongoTemplate;\nimport org.springframework.data.mongodb.core.query.Criteria;\nimport org.springframework.data.mongodb.core.query.Query;\nimport org.springframework.stereotype.Service;\n\n@Service\n@RequiredArgsConstructor\npublic class ${entityName}Service {\n\n    private static final Set<String> ALLOWED_SORT = Set.of("createdAt", "updatedAt", "name");\n\n    private final ${entityName}Repository repository;\n    private final ${entityName}Mapper mapper;\n    private final MongoTemplate mongoTemplate;\n    private final AppProperties appProperties;\n\n    public PageResponse<${entityName}Response> list(PageRequestDto pageRequest) {\n        Pageable pageable = pageRequest.toPageable(appProperties.getPagination().getMaxPageSize(), ALLOWED_SORT);\n        Criteria criteria = Criteria.where("deleted").is(false);\n        List<${entityName}> items = mongoTemplate.find(Query.query(criteria).with(pageable), ${entityName}.class);\n        long total = mongoTemplate.count(Query.query(criteria), ${entityName}.class);\n        return PageResponse.from(new PageImpl<>(items.stream().map(mapper::toResponse).toList(), pageable, total));\n    }\n\n    public ${entityName}Response getById(String id) {\n        return mapper.toResponse(findActive(id));\n    }\n\n    public ${entityName}Response create(Create${entityName}Request request) {\n        return mapper.toResponse(repository.save(mapper.toEntity(request)));\n    }\n\n    public ${entityName}Response update(String id, Update${entityName}Request request) {\n        ${entityName} entity = findActive(id);\n        mapper.updateEntity(request, entity);\n        return mapper.toResponse(repository.save(entity));\n    }\n\n    public void softDelete(String id, String actorId) {\n        ${entityName} entity = findActive(id);\n        entity.setDeleted(true);\n        entity.setDeletedAt(Instant.now());\n        entity.setDeletedBy(actorId);\n        repository.save(entity);\n    }\n\n    private ${entityName} findActive(String id) {\n        return repository.findByIdAndDeletedFalse(id).orElseThrow(() -> new ResourceNotFoundException("${entityName}", id));\n    }\n}\n`,
  );

  writeSafe(
    `${baseSrc}/controller/${entityName}Controller.java`,
    `package ${modPkg}.controller;\n\nimport ${basePackage}.common.pagination.PageRequestDto;\nimport ${basePackage}.common.pagination.PageResponse;\nimport ${basePackage}.common.response.ApiResponse;\nimport ${basePackage}.security.principal.AuthenticatedUser;\nimport ${modPkg}.dto.request.Create${entityName}Request;\nimport ${modPkg}.dto.request.Update${entityName}Request;\nimport ${modPkg}.dto.response.${entityName}Response;\nimport ${modPkg}.service.${entityName}Service;\nimport jakarta.validation.Valid;\nimport lombok.RequiredArgsConstructor;\nimport org.springframework.http.HttpStatus;\nimport org.springframework.http.ResponseEntity;\nimport org.springframework.security.access.prepost.PreAuthorize;\nimport org.springframework.security.core.annotation.AuthenticationPrincipal;\nimport org.springframework.web.bind.annotation.DeleteMapping;\nimport org.springframework.web.bind.annotation.GetMapping;\nimport org.springframework.web.bind.annotation.ModelAttribute;\nimport org.springframework.web.bind.annotation.PatchMapping;\nimport org.springframework.web.bind.annotation.PathVariable;\nimport org.springframework.web.bind.annotation.PostMapping;\nimport org.springframework.web.bind.annotation.RequestBody;\nimport org.springframework.web.bind.annotation.RequestMapping;\nimport org.springframework.web.bind.annotation.RestController;\n\n@RestController\n@RequestMapping("/api/v1/${routeSlug}s")\n@RequiredArgsConstructor\npublic class ${entityName}Controller {\n\n    private final ${entityName}Service service;\n\n    @GetMapping\n    @PreAuthorize("isAuthenticated()")\n    public ResponseEntity<ApiResponse<PageResponse<${entityName}Response>>> list(@Valid @ModelAttribute PageRequestDto pageRequest) {\n        return ResponseEntity.ok(ApiResponse.ok(service.list(pageRequest)));\n    }\n\n    @GetMapping("/{id}")\n    @PreAuthorize("isAuthenticated()")\n    public ResponseEntity<ApiResponse<${entityName}Response>> getById(@PathVariable String id) {\n        return ResponseEntity.ok(ApiResponse.ok(service.getById(id)));\n    }\n\n    @PostMapping\n    @PreAuthorize("isAuthenticated()")\n    public ResponseEntity<ApiResponse<${entityName}Response>> create(@Valid @RequestBody Create${entityName}Request request) {\n        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.create(request)));\n    }\n\n    @PatchMapping("/{id}")\n    @PreAuthorize("isAuthenticated()")\n    public ResponseEntity<ApiResponse<${entityName}Response>> update(@PathVariable String id, @Valid @RequestBody Update${entityName}Request request) {\n        return ResponseEntity.ok(ApiResponse.ok(service.update(id, request)));\n    }\n\n    @DeleteMapping("/{id}")\n    @PreAuthorize("isAuthenticated()")\n    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id, @AuthenticationPrincipal AuthenticatedUser actor) {\n        service.softDelete(id, actor.getUserId());\n        return ResponseEntity.ok(ApiResponse.ok(null));\n    }\n}\n`,
  );

  writeSafe(
    `${baseTest}/${entityName}CrudTest.java`,
    `package ${modPkg};\n\nimport static org.assertj.core.api.Assertions.assertThat;\nimport static org.mockito.ArgumentMatchers.any;\nimport static org.mockito.Mockito.mock;\nimport static org.mockito.Mockito.when;\n\nimport ${basePackage}.config.AppProperties;\nimport ${modPkg}.dto.request.Create${entityName}Request;\nimport ${modPkg}.dto.response.${entityName}Response;\nimport ${modPkg}.entity.${entityName};\nimport ${modPkg}.mapper.${entityName}Mapper;\nimport ${modPkg}.repository.${entityName}Repository;\nimport ${modPkg}.service.${entityName}Service;\nimport java.time.Instant;\nimport org.junit.jupiter.api.Test;\nimport org.springframework.data.mongodb.core.MongoTemplate;\n\nclass ${entityName}CrudTest {\n\n    @Test\n    void createPersistsEntity() {\n        ${entityName}Repository repo = mock(${entityName}Repository.class);\n        ${entityName}Mapper mapper = mock(${entityName}Mapper.class);\n        ${entityName} entity = new ${entityName}();\n        ${entityName}Response resp = new ${entityName}Response("1", "Test", "Desc", Instant.now(), Instant.now());\n        when(mapper.toEntity(any())).thenReturn(entity);\n        when(repo.save(entity)).thenReturn(entity);\n        when(mapper.toResponse(entity)).thenReturn(resp);\n\n        ${entityName}Service service = new ${entityName}Service(repo, mapper, mock(MongoTemplate.class), new AppProperties());\n        assertThat(service.create(new Create${entityName}Request("Test", "Desc")).id()).isEqualTo("1");\n    }\n}\n`,
  );

  console.log(`Generated CRUD module "${entityName}" at ${baseSrc}`);
}

main();
