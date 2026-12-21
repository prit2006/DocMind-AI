import React from 'react';
import { Handle, Position, type NodeProps } from '@xyflow/react';
import type { CodeFunction, ComponentType } from '../../types/visualizer';

const TYPE_STYLES: Record<ComponentType, { border: string; badge: string; text: string }> = {
  CONTROLLER: {
    border: 'border-indigo-500/70',
    badge: 'bg-indigo-500/20 text-indigo-300 border-indigo-500/40',
    text: 'Controller',
  },
  SERVICE: {
    border: 'border-emerald-500/70',
    badge: 'bg-emerald-500/20 text-emerald-300 border-emerald-500/40',
    text: 'Service',
  },
  REPOSITORY: {
    border: 'border-amber-500/70',
    badge: 'bg-amber-500/20 text-amber-300 border-amber-500/40',
    text: 'Repository',
  },
  UTILITY: {
    border: 'border-cyan-500/70',
    badge: 'bg-cyan-500/20 text-cyan-300 border-cyan-500/40',
    text: 'Utility',
  },
  OTHER: {
    border: 'border-slate-600',
    badge: 'bg-slate-700/60 text-slate-300 border-slate-600',
    text: 'Function',
  },
};

export interface FunctionNodeData extends Record<string, unknown> {
  fn: CodeFunction;
  isSelected?: boolean;
  isHighlighted?: boolean;
  isDimmed?: boolean;
}

const FunctionNode: React.FC<NodeProps> = ({ data }) => {
  const { fn, isSelected, isHighlighted, isDimmed } = data as FunctionNodeData;
  const style = TYPE_STYLES[fn.componentType] || TYPE_STYLES.OTHER;

  return (
    <div
      className={`min-w-[210px] max-w-[250px] rounded-xl bg-[#0f172a] border-2 px-3 py-2.5 shadow-lg transition-all ${
        isSelected
          ? 'border-purple-400 ring-2 ring-purple-500/40 scale-[1.02]'
          : isHighlighted
          ? 'border-sky-400 ring-1 ring-sky-400/30'
          : style.border
      } ${isDimmed ? 'opacity-30' : 'opacity-100'}`}
    >
      <Handle type="target" position={Position.Top} className="!bg-indigo-400 !w-2.5 !h-2.5" />

      <div className="flex items-center justify-between gap-2 mb-1">
        <span className={`text-[10px] font-semibold px-1.5 py-0.5 rounded border ${style.badge}`}>
          {style.text}
        </span>
        <span className="text-[10px] text-slate-400 font-mono">{fn.language}</span>
      </div>

      <div className="text-xs font-bold text-white truncate" title={fn.signature}>
        {fn.name}()
      </div>

      {fn.className && (
        <div className="text-[11px] text-slate-400 truncate mt-0.5">{fn.className}</div>
      )}

      <div className="flex items-center justify-between text-[10px] text-slate-500 mt-2 pt-1.5 border-t border-slate-800">
        <span>L{fn.lineNumber}</span>
        <div className="flex items-center gap-2">
          <span title="Incoming calls">in: {fn.incomingCount}</span>
          <span title="Outgoing calls">out: {fn.outgoingCount}</span>
        </div>
      </div>

      <Handle type="source" position={Position.Bottom} className="!bg-purple-400 !w-2.5 !h-2.5" />
    </div>
  );
};

export default FunctionNode;
