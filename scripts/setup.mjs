#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';
import readline from 'node:readline/promises';
import { stdin as input, stdout as output } from 'node:process';

const ROOT_DIR = path.resolve(process.cwd());

function parseArgs(argv) {
  const args = {};
  for (let i = 0; i < argv.length; i += 1) {
    const token = argv[i];
    if (token.startsWith('--')) {
      const key = token.slice(2);
      const next = argv[i + 1];
      if (!next || next.startsWith('--')) {
        args[key] = true;
      } else {
        args[key] = next;
        i += 1;
      }
    }
  }
  return args;
}

function assertSafeIdentifier(value, pattern, label) {
  if (!value || !pattern.test(value)) {
    throw new Error(`Invalid ${label}: "${value}"`);
  }
}

function resolveInsideRoot(relativePath) {
  const resolved = path.resolve(ROOT_DIR, relativePath);
  if (!resolved.startsWith(ROOT_DIR + path.sep) && resolved !== ROOT_DIR) {
    throw new Error(`Path traversal blocked: ${relativePath}`);
  }
  return resolved;
}

function walkFiles(dir, extensions, results = []) {
  if (!fs.existsSync(dir)) return results;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (entry.name === 'target' || entry.name === '.git' || entry.name === 'node_modules') {
      continue;
    }
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      walkFiles(full, extensions, results);
    } else if (extensions.some((ext) => entry.name.endsWith(ext))) {
      results.push(full);
    }
  }
  return results;
}

function detectCurrentPackage() {
  const pomPath = resolveInsideRoot('pom.xml');
  if (!fs.existsSync(pomPath)) {
    throw new Error('pom.xml not found in current working directory.');
  }
  const pom = fs.readFileSync(pomPath, 'utf8');
  const groupMatch = pom.match(/<groupId>([^<]+)<\/groupId>/g);
  const currentGroup = groupMatch && groupMatch[1] ? groupMatch[1].replace(/<\/?groupId>/g, '') : 'com.starter';
  const javaRoot = resolveInsideRoot('src/main/java');
  const javaFiles = walkFiles(javaRoot, ['.java']);
  for (const file of javaFiles) {
    if (file.endsWith('CoreApplication.java')) {
      const content = fs.readFileSync(file, 'utf8');
      const pkgMatch = content.match(/^package\s+([a-zA-Z0-9_.]+);/m);
      if (pkgMatch) return { currentGroup, currentPackage: pkgMatch[1] };
    }
  }
  return { currentGroup, currentPackage: 'com.starter.core' };
}

function movePackageTree(baseDir, oldPkg, newPkg, dryRun) {
  if (oldPkg === newPkg) return;
  const oldSub = path.join(baseDir, ...oldPkg.split('.'));
  const newSub = path.join(baseDir, ...newPkg.split('.'));
  if (!fs.existsSync(oldSub)) return;

  const files = walkFiles(oldSub, ['.java']);
  for (const srcFile of files) {
    const rel = path.relative(oldSub, srcFile);
    const destFile = path.join(newSub, rel);
    if (!dryRun) {
      fs.mkdirSync(path.dirname(destFile), { recursive: true });
      fs.renameSync(srcFile, destFile);
    }
  }
  if (!dryRun) {
    fs.rmSync(oldSub, { recursive: true, force: true });
  }
}

async function main() {
  const args = parseArgs(process.argv.slice(2));
  const dryRun = Boolean(args['dry-run']);
  const { currentGroup, currentPackage } = detectCurrentPackage();

  let appName = args.name;
  let groupId = args.group;
  let basePackage = args.package;

  if (!args['non-interactive'] && (!appName || !groupId || !basePackage)) {
    const rl = readline.createInterface({ input, output });
    try {
      appName = appName || (await rl.question('Project artifact/app name (e.g. my-api): ')) || 'spring-boot-core-starter';
      groupId = groupId || (await rl.question(`Maven groupId [${currentGroup}]: `)) || currentGroup;
      basePackage = basePackage || (await rl.question(`Base Java package [${currentPackage}]: `)) || currentPackage;
    } finally {
      rl.close();
    }
  } else {
    appName = appName || 'spring-boot-core-starter';
    groupId = groupId || currentGroup;
    basePackage = basePackage || currentPackage;
  }

  assertSafeIdentifier(appName, /^[a-z][a-z0-9-]{1,60}$/, 'app name');
  assertSafeIdentifier(groupId, /^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$/, 'Maven groupId');
  assertSafeIdentifier(basePackage, /^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$/, 'Java package');

  console.log(`Configuring project: name=${appName}, groupId=${groupId}, package=${basePackage}${dryRun ? ' (DRY RUN)' : ''}`);

  const pomPath = resolveInsideRoot('pom.xml');
  let pom = fs.readFileSync(pomPath, 'utf8');
  pom = pom.replace(new RegExp(`<groupId>${currentGroup.replace(/\./g, '\\.')}</groupId>`), `<groupId>${groupId}</groupId>`);
  pom = pom.replace(/<artifactId>spring-boot-core-starter<\/artifactId>/, `<artifactId>${appName}</artifactId>`);
  pom = pom.replace(/<name>spring-boot-core-starter<\/name>/, `<name>${appName}</name>`);
  if (!dryRun) {
    fs.writeFileSync(pomPath, pom, 'utf8');
  }

  const targetFiles = [
    ...walkFiles(resolveInsideRoot('src'), ['.java', '.yml', '.yaml', '.xml']),
    resolveInsideRoot('.env.example'),
  ].filter((f) => fs.existsSync(f));

  for (const file of targetFiles) {
    let content = fs.readFileSync(file, 'utf8');
    let updated = content
      .replaceAll(currentPackage, basePackage)
      .replaceAll('spring-boot-core-starter', appName);
    if (updated !== content && !dryRun) {
      fs.writeFileSync(file, updated, 'utf8');
    }
  }

  movePackageTree(resolveInsideRoot('src/main/java'), currentPackage, basePackage, dryRun);
  movePackageTree(resolveInsideRoot('src/test/java'), currentPackage, basePackage, dryRun);

  console.log('Setup complete.');
}

main().catch((err) => {
  console.error(err.message);
  process.exit(1);
});
