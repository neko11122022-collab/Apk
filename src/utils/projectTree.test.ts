import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildFileTree,
  filterProjectFiles,
  formatBytes,
  tokenizeCodeLine,
  type ProjectFile,
} from './projectTree';

const sampleFiles: ProjectFile[] = [
  {
    path: 'app/src/main/java/com/riseup/smartalarm/alarm/AlarmScheduler.kt',
    name: 'AlarmScheduler.kt',
    language: 'kotlin',
    lines: 120,
    sizeBytes: 4200,
    content: 'class AlarmScheduler',
  },
  {
    path: 'app/src/main/AndroidManifest.xml',
    name: 'AndroidManifest.xml',
    language: 'xml',
    lines: 80,
    sizeBytes: 2400,
    content: '<manifest />',
  },
  {
    path: 'README.md',
    name: 'README.md',
    language: 'markdown',
    lines: 40,
    sizeBytes: 1500,
    content: '# RISEUP',
  },
];

test('filterProjectFiles matches path, filename, and language case-insensitively', () => {
  assert.equal(filterProjectFiles(sampleFiles, 'scheduler').length, 1);
  assert.equal(filterProjectFiles(sampleFiles, 'XML').length, 1);
  assert.equal(filterProjectFiles(sampleFiles, '   ').length, 3);
  assert.equal(filterProjectFiles(sampleFiles, 'nonexistent').length, 0);
});

test('buildFileTree puts folders before files and nests accurately', () => {
  const tree = buildFileTree(sampleFiles);
  assert.equal(tree[0].name, 'app');
  assert.equal(tree[0].isFolder, true);
  assert.equal(tree[1].name, 'README.md');
  assert.equal(tree[1].isFolder, false);
});

test('tokenizeCodeLine identifies Kotlin keywords, annotations, strings, and comments', () => {
  const tokens = tokenizeCodeLine('@Composable fun greet() = "RISEUP" // comment', 'kotlin');
  assert.deepEqual(tokens[0], { kind: 'annotation', text: '@Composable' });
  assert.ok(tokens.some((t) => t.kind === 'keyword' && t.text === 'fun'));
  assert.ok(tokens.some((t) => t.kind === 'string' && t.text === '"RISEUP"'));
  assert.ok(tokens.some((t) => t.kind === 'comment' && t.text === '// comment'));
});

test('formatBytes formats bytes, KB, and MB cleanly', () => {
  assert.equal(formatBytes(512), '512 B');
  assert.equal(formatBytes(2048), '2.0 KB');
  assert.equal(formatBytes(2 * 1024 * 1024), '2.00 MB');
});
