export interface ProjectFile {
  path: string;
  name: string;
  language: string;
  lines: number;
  sizeBytes: number;
  content: string;
}

export interface TreeNode {
  name: string;
  fullPath: string;
  isFolder: boolean;
  children: TreeNode[];
  file?: ProjectFile;
}

export function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export function filterProjectFiles(files: ProjectFile[], query: string): ProjectFile[] {
  const normalized = query.trim().toLowerCase();
  if (!normalized) return files;
  return files.filter(
    (file) =>
      file.path.toLowerCase().includes(normalized) ||
      file.name.toLowerCase().includes(normalized) ||
      file.language.toLowerCase().includes(normalized)
  );
}

export function buildFileTree(files: ProjectFile[]): TreeNode[] {
  const root: TreeNode[] = [];

  for (const file of files) {
    const parts = file.path.split('/');
    let currentLevel = root;
    let builtPath = '';

    for (let i = 0; i < parts.length; i++) {
      const part = parts[i];
      builtPath = builtPath ? `${builtPath}/${part}` : part;
      const isLast = i === parts.length - 1;

      let existing = currentLevel.find((node) => node.name === part && node.isFolder === !isLast);
      if (!existing) {
        existing = {
          name: part,
          fullPath: builtPath,
          isFolder: !isLast,
          children: [],
          file: isLast ? file : undefined,
        };
        currentLevel.push(existing);
      }
      currentLevel = existing.children;
    }
  }

  const sortNodes = (nodes: TreeNode[]) => {
    nodes.sort((a, b) => {
      if (a.isFolder !== b.isFolder) return a.isFolder ? -1 : 1;
      return a.name.localeCompare(b.name);
    });
    for (const node of nodes) {
      if (node.isFolder) sortNodes(node.children);
    }
  };

  sortNodes(root);
  return root;
}

export type TokenKind = 'plain' | 'keyword' | 'string' | 'comment' | 'annotation' | 'number';

export interface CodeToken {
  kind: TokenKind;
  text: string;
}

const KOTLIN_KEYWORDS = new Set([
  'package',
  'import',
  'class',
  'data',
  'object',
  'interface',
  'enum',
  'fun',
  'val',
  'var',
  'private',
  'public',
  'override',
  'abstract',
  'companion',
  'return',
  'if',
  'else',
  'when',
  'for',
  'while',
  'do',
  'in',
  'is',
  'as',
  'true',
  'false',
  'null',
  'suspend',
  'lateinit',
  'const',
  'by',
  'this',
  'super',
]);

export function tokenizeCodeLine(line: string, language: string): CodeToken[] {
  if (!line) return [{ kind: 'plain', text: ' ' }];
  if (language !== 'kotlin' && language !== 'gradle') {
    if (line.trimStart().startsWith('<!--') || line.trimStart().startsWith('#')) {
      return [{ kind: 'comment', text: line }];
    }
    return [{ kind: 'plain', text: line }];
  }

  const tokens: CodeToken[] = [];
  let i = 0;

  while (i < line.length) {
    // Line comment
    if (line.startsWith('//', i)) {
      tokens.push({ kind: 'comment', text: line.slice(i) });
      break;
    }

    // String literal
    if (line[i] === '"') {
      let j = i + 1;
      while (j < line.length) {
        if (line[j] === '\\' && j + 1 < line.length) {
          j += 2;
          continue;
        }
        if (line[j] === '"') {
          j += 1;
          break;
        }
        j += 1;
      }
      tokens.push({ kind: 'string', text: line.slice(i, j) });
      i = j;
      continue;
    }

    // Annotation
    if (line[i] === '@' && /[A-Za-z]/.test(line[i + 1] ?? '')) {
      let j = i + 1;
      while (j < line.length && /[A-Za-z0-9_]/.test(line[j])) j++;
      tokens.push({ kind: 'annotation', text: line.slice(i, j) });
      i = j;
      continue;
    }

    // Number
    if (/[0-9]/.test(line[i]) && !/[A-Za-z_]/.test(line[i - 1] ?? '')) {
      let j = i + 1;
      while (j < line.length && /[0-9._xLf]/.test(line[j])) j++;
      tokens.push({ kind: 'number', text: line.slice(i, j) });
      i = j;
      continue;
    }

    // Identifier or keyword
    if (/[A-Za-z_]/.test(line[i])) {
      let j = i + 1;
      while (j < line.length && /[A-Za-z0-9_]/.test(line[j])) j++;
      const word = line.slice(i, j);
      tokens.push({
        kind: KOTLIN_KEYWORDS.has(word) ? 'keyword' : 'plain',
        text: word,
      });
      i = j;
      continue;
    }

    // Punctuation / whitespace
    let j = i + 1;
    while (
      j < line.length &&
      !line.startsWith('//', j) &&
      line[j] !== '"' &&
      line[j] !== '@' &&
      !/[A-Za-z0-9_]/.test(line[j])
    ) {
      j++;
    }
    tokens.push({ kind: 'plain', text: line.slice(i, j) });
    i = j;
  }

  return tokens;
}
