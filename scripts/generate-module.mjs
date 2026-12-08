#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';

const ROOT_DIR = path.resolve(process.cwd());

function toPascalCase(kebab) {
  return kebab
    .split('-')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join('');
}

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
  const moduleName = positional[0];
  if (!moduleName || !/^[a-z][a-z0-9-]{1,40}$/.test(moduleName)) {
    console.error('Usage: node scripts/generate-module.mjs <kebab-module-name> [--base-package com.starter.core]');
    process.exit(1);
  }

  const basePackage = flags['base-package'] || 'com.starter.core';
  if (!/^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$/.test(basePackage)) {
    throw new Error(`Invalid base package: ${basePackage}`);
  }

  const pkgSegment = moduleName.replace(/-/g, '');
  const className = toPascalCase(moduleName);
  const pkgPath = basePackage.replace(/\./g, '/');
  const modPkg = `${basePackage}.modules.${pkgSegment}`;
  const baseSrc = `src/main/java/${pkgPath}/modules/${pkgSegment}`;
  const baseTest = `src/test/java/${pkgPath}/modules/${pkgSegment}`;

  writeSafe(
    `${baseSrc}/entity/${className}.java`,
    `package ${modPkg}.entity;\n\nimport ${basePackage}.infrastructure.mongodb.BaseDocument;\nimport lombok.Getter;\nimport lombok.Setter;\nimport org.springframework.data.mongodb.core.mapping.Document;\n\n@Getter\n@Setter\n@Document(collection = "${pkgSegment}s")\npublic class ${className} extends BaseDocument {\n\n    private String name;\n    private boolean active = true;\n}\n`,
  );

  writeSafe(
    `${baseSrc}/repository/${className}Repository.java`,
    `package ${modPkg}.repository;\n\nimport ${modPkg}.entity.${className};\nimport org.springframework.data.mongodb.repository.MongoRepository;\n\npublic interface ${className}Repository extends MongoRepository<${className}, String> {}\n`,
  );

  writeSafe(
    `${baseSrc}/dto/response/${className}Response.java`,
    `package ${modPkg}.dto.response;\n\nimport java.time.Instant;\n\npublic record ${className}Response(String id, String name, boolean active, Instant createdAt) {}\n`,
  );

  writeSafe(
    `${baseSrc}/service/${className}Service.java`,
    `package ${modPkg}.service;\n\nimport ${basePackage}.common.exception.ResourceNotFoundException;\nimport ${modPkg}.dto.response.${className}Response;\nimport ${modPkg}.entity.${className};\nimport ${modPkg}.repository.${className}Repository;\nimport java.util.List;\nimport lombok.RequiredArgsConstructor;\nimport org.springframework.stereotype.Service;\n\n@Service\n@RequiredArgsConstructor\npublic class ${className}Service {\n\n    private final ${className}Repository repository;\n\n    public List<${className}Response> listAll() {\n        return repository.findAll().stream().map(this::toResponse).toList();\n    }\n\n    public ${className}Response getById(String id) {\n        ${className} entity = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("${className}", id));\n        return toResponse(entity);\n    }\n\n    private ${className}Response toResponse(${className} entity) {\n        return new ${className}Response(entity.getId(), entity.getName(), entity.isActive(), entity.getCreatedAt());\n    }\n}\n`,
  );

  writeSafe(
    `${baseSrc}/controller/${className}Controller.java`,
    `package ${modPkg}.controller;\n\nimport ${basePackage}.common.response.ApiResponse;\nimport ${modPkg}.dto.response.${className}Response;\nimport ${modPkg}.service.${className}Service;\nimport java.util.List;\nimport lombok.RequiredArgsConstructor;\nimport org.springframework.http.ResponseEntity;\nimport org.springframework.security.access.prepost.PreAuthorize;\nimport org.springframework.web.bind.annotation.GetMapping;\nimport org.springframework.web.bind.annotation.PathVariable;\nimport org.springframework.web.bind.annotation.RequestMapping;\nimport org.springframework.web.bind.annotation.RestController;\n\n@RestController\n@RequestMapping("/api/v1/${moduleName}s")\n@RequiredArgsConstructor\npublic class ${className}Controller {\n\n    private final ${className}Service service;\n\n    @GetMapping\n    @PreAuthorize("isAuthenticated()")\n    public ResponseEntity<ApiResponse<List<${className}Response>>> list() {\n        return ResponseEntity.ok(ApiResponse.ok(service.listAll()));\n    }\n\n    @GetMapping("/{id}")\n    @PreAuthorize("isAuthenticated()")\n    public ResponseEntity<ApiResponse<${className}Response>> getById(@PathVariable String id) {\n        return ResponseEntity.ok(ApiResponse.ok(service.getById(id)));\n    }\n}\n`,
  );

  writeSafe(
    `${baseTest}/${className}ServiceTest.java`,
    `package ${modPkg};\n\nimport static org.assertj.core.api.Assertions.assertThat;\nimport static org.mockito.Mockito.mock;\nimport static org.mockito.Mockito.when;\n\nimport ${modPkg}.entity.${className};\nimport ${modPkg}.repository.${className}Repository;\nimport ${modPkg}.service.${className}Service;\nimport java.util.List;\nimport org.junit.jupiter.api.Test;\n\nclass ${className}ServiceTest {\n\n    @Test\n    void listAllReturnsMappedItems() {\n        ${className}Repository repo = mock(${className}Repository.class);\n        ${className} entity = new ${className}();\n        entity.setId("1");\n        entity.setName("Sample");\n        when(repo.findAll()).thenReturn(List.of(entity));\n\n        ${className}Service service = new ${className}Service(repo);\n        assertThat(service.listAll()).hasSize(1);\n    }\n}\n`,
  );

  console.log(`Generated module "${moduleName}" at ${baseSrc}`);
}

main();
