import { useState } from 'react';
import { Check, Copy, Download } from 'lucide-react';
import { formatBytes, tokenizeCodeLine, type ProjectFile } from '../utils/projectTree';

interface CodeViewerProps {
  file: ProjectFile;
}

const TOKEN_CLASSES: Record<string, string> = {
  plain: 'text-[#E2E8F0]',
  keyword: 'text-[#60A5FA] font-medium',
  string: 'text-[#86EFAC]',
  comment: 'text-[#64748B] italic',
  annotation: 'text-[#FCD34D]',
  number: 'text-[#93C5FD]',
};

export function CodeViewer({ file }: CodeViewerProps) {
  const [copied, setCopied] = useState(false);

  const lines = file.content.split('\n');

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(file.content);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      const textarea = document.createElement('textarea');
      textarea.value = file.content;
      textarea.style.position = 'fixed';
      textarea.style.opacity = '0';
      document.body.appendChild(textarea);
      textarea.select();
      document.execCommand('copy');
      document.body.removeChild(textarea);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    }
  };

  const handleDownloadFile = () => {
    const blob = new Blob([file.content], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = file.name;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="flex flex-col h-full min-h-0 bg-[#080A0E] border border-[#1C212C] rounded-xl overflow-hidden">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 px-4 py-3 border-b border-[#1C212C] bg-[#0D1016]">
        <div className="min-w-0">
          <div className="text-sm font-medium text-[#F5F7FA] truncate font-mono">
            {file.path}
          </div>
          <div className="mt-0.5 text-xs text-[#8A94A6] tabular-nums">
            {file.language} · {file.lines} lines · {formatBytes(file.sizeBytes)}
          </div>
        </div>
        <div className="flex items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={handleDownloadFile}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium text-[#CBD5E1] border border-[#252C3A] rounded-lg hover:bg-[#161B25] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            aria-label={`Download ${file.name}`}
          >
            <Download className="w-3.5 h-3.5" />
            Save File
          </button>
          <button
            type="button"
            onClick={handleCopy}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium text-[#F5F7FA] bg-[#161D29] border border-[#283244] rounded-lg hover:bg-[#1E2737] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            aria-label={`Copy ${file.name}`}
          >
            {copied ? (
              <>
                <Check className="w-3.5 h-3.5 text-[#30D158]" />
                Copied
              </>
            ) : (
              <>
                <Copy className="w-3.5 h-3.5" />
                Copy
              </>
            )}
          </button>
        </div>
      </div>

      <div className="flex-1 overflow-auto code-scroll p-4 font-mono text-[13px] leading-6">
        <table className="w-full border-collapse">
          <tbody>
            {lines.map((line, idx) => {
              const tokens = tokenizeCodeLine(line, file.language);
              return (
                <tr key={idx} className="hover:bg-[#11151E]/80">
                  <td className="select-none pr-5 text-right align-top text-[#4B5565] tabular-nums w-10">
                    {idx + 1}
                  </td>
                  <td className="whitespace-pre text-[#E2E8F0]">
                    {tokens.map((token, tIdx) => (
                      <span key={tIdx} className={TOKEN_CLASSES[token.kind]}>
                        {token.text}
                      </span>
                    ))}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </div>
  );
}
