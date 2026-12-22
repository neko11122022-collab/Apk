import { useMemo, useState } from 'react';
import { ChevronDown, ChevronRight, Download, FileCode2, Folder, FolderOpen, Search, X } from 'lucide-react';
import projectData from './generated/androidProject.json';
import {
  buildFileTree,
  filterProjectFiles,
  formatBytes,
  type ProjectFile,
  type TreeNode,
} from './utils/projectTree';
import { CodeViewer } from './components/CodeViewer';
import { ArchitectureView } from './components/ArchitectureView';
import { BuildGuideView } from './components/BuildGuideView';

type ActiveSection = 'source' | 'architecture' | 'build';

const DEFAULT_EXPANDED = new Set([
  'app',
  'app/src',
  'app/src/main',
  'app/src/main/java',
  'app/src/main/java/com',
  'app/src/main/java/com/riseup',
  'app/src/main/java/com/riseup/smartalarm',
  'app/src/main/java/com/riseup/smartalarm/alarm',
  'app/src/main/java/com/riseup/smartalarm/ui',
  'app/src/main/java/com/riseup/smartalarm/ui/screens',
]);

export default function App() {
  const files = projectData.files as ProjectFile[];
  const audit = projectData.audit;

  const [activeSection, setActiveSection] = useState<ActiveSection>('source');
  const [searchQuery, setSearchQuery] = useState('');
  const [expandedFolders, setExpandedFolders] = useState<Set<string>>(() => new Set(DEFAULT_EXPANDED));
  const [selectedPath, setSelectedPath] = useState<string>(() => {
    const preferred = files.find((f) => f.name === 'AlarmScheduler.kt');
    return preferred?.path ?? files[0].path;
  });

  const filteredFiles = useMemo(() => filterProjectFiles(files, searchQuery), [files, searchQuery]);
  const tree = useMemo(() => buildFileTree(filteredFiles), [filteredFiles]);
  const selectedFile = useMemo(
    () => files.find((f) => f.path === selectedPath) ?? files[0],
    [files, selectedPath]
  );

  const toggleFolder = (path: string) => {
    setExpandedFolders((prev) => {
      const next = new Set(prev);
      if (next.has(path)) next.delete(path);
      else next.add(path);
      return next;
    });
  };

  const renderTreeNodes = (nodes: TreeNode[], depth: number) => {
    return nodes.map((node) => {
      const paddingLeft = 8 + depth * 10;
      if (node.isFolder) {
        const isOpen = searchQuery.trim().length > 0 || expandedFolders.has(node.fullPath);
        return (
          <div key={node.fullPath}>
            <button
              type="button"
              onClick={() => toggleFolder(node.fullPath)}
              style={{ paddingLeft }}
              className="w-full flex items-center gap-1.5 py-1.5 pr-2 text-left text-[13px] text-[#B8C2D1] hover:bg-[#141821] hover:text-[#F5F7FA] rounded-md transition-colors cursor-pointer"
            >
              {isOpen ? (
                <ChevronDown className="w-3.5 h-3.5 text-[#64748B] shrink-0" />
              ) : (
                <ChevronRight className="w-3.5 h-3.5 text-[#64748B] shrink-0" />
              )}
              {isOpen ? (
                <FolderOpen className="w-3.5 h-3.5 text-[#0A84FF] shrink-0" />
              ) : (
                <Folder className="w-3.5 h-3.5 text-[#64748B] shrink-0" />
              )}
              <span className="truncate">{node.name}</span>
            </button>
            {isOpen && <div>{renderTreeNodes(node.children, depth + 1)}</div>}
          </div>
        );
      }

      const active = node.fullPath === selectedPath;
      return (
        <button
          key={node.fullPath}
          type="button"
          onClick={() => setSelectedPath(node.fullPath)}
          style={{ paddingLeft: paddingLeft + 10 }}
          className={`w-full flex items-center gap-2 py-1.5 pr-2 text-left text-[13px] rounded-md transition-colors cursor-pointer ${
            active
              ? 'bg-[#0A84FF]/15 text-[#F5F7FA] font-medium'
              : 'text-[#98A2B3] hover:bg-[#141821] hover:text-[#E2E8F0]'
          }`}
        >
          <FileCode2
            className={`w-3.5 h-3.5 shrink-0 ${active ? 'text-[#0A84FF]' : 'text-[#64748B]'}`}
          />
          <span className="truncate font-mono text-[12px]">{node.name}</span>
        </button>
      );
    });
  };

  return (
    <div className="min-h-screen flex flex-col bg-[#050507] text-[#F5F7FA]">
      {/* Top Bar Contract: Brand — Nav Links — Primary CTA */}
      <header className="sticky top-0 z-20 flex items-center justify-between gap-8 px-6 h-16 border-b border-[#181D27] bg-[#050507]/95 backdrop-blur">
        <button
          type="button"
          onClick={() => setActiveSection('source')}
          className="font-display text-lg font-bold tracking-[0.14em] text-[#F5F7FA] whitespace-nowrap shrink-0 cursor-pointer"
        >
          RISEUP
        </button>

        <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-[#98A2B3]">
          <button
            type="button"
            onClick={() => setActiveSection('source')}
            className={`transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              activeSection === 'source' ? 'text-[#F5F7FA]' : 'hover:text-[#F5F7FA]'
            }`}
          >
            Source Code
          </button>
          <button
            type="button"
            onClick={() => setActiveSection('architecture')}
            className={`transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              activeSection === 'architecture' ? 'text-[#F5F7FA]' : 'hover:text-[#F5F7FA]'
            }`}
          >
            Architecture
          </button>
          <button
            type="button"
            onClick={() => setActiveSection('build')}
            className={`transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              activeSection === 'build' ? 'text-[#F5F7FA]' : 'hover:text-[#F5F7FA]'
            }`}
          >
            Build Guide
          </button>
        </nav>

        <a
          href="/riseup-android-project.zip"
          download="riseup-android-project.zip"
          className="inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold text-white bg-[#0A84FF] rounded-lg hover:bg-[#1E90FF] transition-colors whitespace-nowrap shrink-0"
        >
          <Download className="w-3.5 h-3.5" />
          Download ZIP
        </a>
      </header>

      {/* Main Content */}
      <main className="flex-1 flex flex-col w-full max-w-[1440px] mx-auto px-4 md:px-6 py-6 gap-5 min-h-0">
        {/* Intro Strip */}
        <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-4 pb-4 border-b border-[#181D27]">
          <div className="space-y-1.5 max-w-3xl">
            <h1 className="font-display text-2xl md:text-3xl font-semibold tracking-tight text-[#F5F7FA] [text-wrap:balance]">
              Native Android Project Explorer
            </h1>
            <p className="text-sm text-[#98A2B3] leading-relaxed">
              This is a read-only viewer for the real Kotlin, Jetpack Compose, Material 3, Room, DataStore, and AlarmManager project inside <span className="font-mono text-[#E2E8F0]">/android</span>. Download the ZIP and open it in Android Studio to compile and test on a device.
            </p>
          </div>
          <div className="text-xs text-[#8A94A6] font-mono tabular-nums lg:whitespace-nowrap shrink-0">
            {audit.packageName} · {audit.kotlinFiles} Kotlin · {audit.xmlFiles} XML · {formatBytes(audit.zipSizeBytes)}
          </div>
        </div>

        {/* Mobile Section Switcher */}
        <div className="flex md:hidden items-center gap-1 p-1 bg-[#0D1016] border border-[#1C212C] rounded-lg">
          {([
            ['source', 'Source'],
            ['architecture', 'Architecture'],
            ['build', 'Build'],
          ] as const).map(([key, label]) => (
            <button
              key={key}
              type="button"
              onClick={() => setActiveSection(key)}
              className={`flex-1 py-2 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                activeSection === key ? 'bg-[#0A84FF] text-white' : 'text-[#98A2B3]'
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        {activeSection === 'source' && (
          <div className="grid grid-cols-1 lg:grid-cols-[340px_1fr] gap-4 flex-1 min-h-[600px]">
            {/* File Tree Sidebar */}
            <aside className="flex flex-col bg-[#0D1016] border border-[#1C212C] rounded-xl overflow-hidden max-h-[260px] lg:max-h-[72vh]">
              <div className="p-3 border-b border-[#1C212C]">
                <div className="relative">
                  <Search className="w-3.5 h-3.5 text-[#64748B] absolute left-3 top-1/2 -translate-y-1/2" />
                  <input
                    type="text"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="Filter files..."
                    aria-label="Filter Android project files"
                    className="w-full pl-8 pr-8 py-1.5 text-xs bg-[#07090D] border border-[#222836] rounded-lg text-[#F5F7FA] placeholder:text-[#64748B] focus:outline-none focus:border-[#0A84FF]"
                  />
                  {searchQuery && (
                    <button
                      type="button"
                      onClick={() => setSearchQuery('')}
                      aria-label="Clear file filter"
                      className="absolute right-2.5 top-1/2 -translate-y-1/2 text-[#64748B] hover:text-[#F5F7FA] cursor-pointer"
                    >
                      <X className="w-3.5 h-3.5" />
                    </button>
                  )}
                </div>
                <div className="mt-2 px-1 text-[11px] text-[#64748B] tabular-nums">
                  Showing {filteredFiles.length} of {files.length} files
                </div>
              </div>

              <div className="flex-1 overflow-y-auto code-scroll p-2 space-y-0.5">
                {tree.length > 0 ? (
                  renderTreeNodes(tree, 0)
                ) : (
                  <div className="px-3 py-8 text-center text-xs text-[#64748B]">
                    No files match &ldquo;{searchQuery}&rdquo;
                  </div>
                )}
              </div>
            </aside>

            {/* Code Viewer */}
            <div className="min-w-0 h-[62vh] lg:h-[72vh]">
              <CodeViewer file={selectedFile} />
            </div>
          </div>
        )}

        {activeSection === 'architecture' && <ArchitectureView />}
        {activeSection === 'build' && <BuildGuideView audit={audit} />}
      </main>
    </div>
  );
}
