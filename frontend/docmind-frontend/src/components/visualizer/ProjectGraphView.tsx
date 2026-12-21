import React, { useMemo, useState, useEffect, useCallback } from 'react';
import {
  ReactFlow,
  Background,
  Controls,
  MiniMap,
  MarkerType,
  useNodesState,
  useEdgesState,
  type Node,
  type Edge,
} from '@xyflow/react';
import '@xyflow/react/dist/style.css';
import dagre from '@dagrejs/dagre';
import {
  Search,
  Sparkles,
  X,
  EyeOff,
  Eye,
  ArrowRight,
  ArrowLeft,
  Code2,
  Loader2,
  RefreshCw,
} from 'lucide-react';
import toast from 'react-hot-toast';
import FunctionNode from './FunctionNode';
import type { CodeFunction, ProjectGraph } from '../../types/visualizer';
import { projectVisualizerApi } from '../../services/projectVisualizerApi';

interface ProjectGraphViewProps {
  graph: ProjectGraph;
  readOnly?: boolean;
  onFilterChange?: (filters: {
    language?: string;
    className?: string;
    filePath?: string;
    packageName?: string;
    search?: string;
  }) => void;
}

const nodeTypes = { functionNode: FunctionNode };

const getLayoutedElements = (nodes: Node[], edges: Edge[]) => {
  const g = new dagre.graphlib.Graph();
  g.setDefaultEdgeLabel(() => ({}));
  g.setGraph({ rankdir: 'TB', nodesep: 50, ranksep: 80 });

  nodes.forEach((node) => {
    g.setNode(node.id, { width: 230, height: 105 });
  });

  edges.forEach((edge) => {
    g.setEdge(edge.source, edge.target);
  });

  dagre.layout(g);

  return nodes.map((node) => {
    const pos = g.node(node.id);
    return {
      ...node,
      position: {
        x: pos.x - 115,
        y: pos.y - 52,
      },
    };
  });
};

const ProjectGraphView: React.FC<ProjectGraphViewProps> = ({ graph, readOnly = false, onFilterChange }) => {
  const [selectedFn, setSelectedFn] = useState<CodeFunction | null>(null);
  const [hideUnrelated, setHideUnrelated] = useState(false);
  const [search, setSearch] = useState('');
  const [language, setLanguage] = useState('');
  const [className, setClassName] = useState('');
  const [filePath, setFilePath] = useState('');
  const [aiMode, setAiMode] = useState<'FUNCTION' | 'CLASS' | 'FLOW' | 'ARCHITECTURE'>('FUNCTION');
  const [aiExplanation, setAiExplanation] = useState<string | null>(null);
  const [aiMeta, setAiMeta] = useState<{ cached: boolean; totalTokens: number } | null>(null);
  const [isExplaining, setIsExplaining] = useState(false);

  const connectedIds = useMemo(() => {
    if (!selectedFn) return new Set<number>();
    const set = new Set<number>([selectedFn.id]);
    graph.edges.forEach((e) => {
      if (e.sourceId === selectedFn.id) set.add(e.targetId);
      if (e.targetId === selectedFn.id) set.add(e.sourceId);
    });
    return set;
  }, [selectedFn, graph.edges]);

  const { initialNodes, initialEdges } = useMemo(() => {
    const visibleFunctions =
      selectedFn && hideUnrelated
        ? graph.nodes.filter((n) => connectedIds.has(n.id))
        : graph.nodes.slice(0, 200); // Cap simultaneous rendered nodes for smooth performance

    const visibleSet = new Set(visibleFunctions.map((f) => f.id));

    const rawEdges: Edge[] = graph.edges
      .filter((e) => visibleSet.has(e.sourceId) && visibleSet.has(e.targetId))
      .map((e) => {
        const isConnected =
          selectedFn && (e.sourceId === selectedFn.id || e.targetId === selectedFn.id);
        return {
          id: `e-${e.id}`,
          source: String(e.sourceId),
          target: String(e.targetId),
          label: e.lineNumber ? `L${e.lineNumber}` : undefined,
          animated: Boolean(isConnected),
          style: {
            stroke: isConnected ? '#a855f7' : '#475569',
            strokeWidth: isConnected ? 2.2 : 1.3,
            opacity: selectedFn && !isConnected ? 0.25 : 0.9,
          },
          labelStyle: { fill: '#94a3b8', fontSize: 10 },
          markerEnd: {
            type: MarkerType.ArrowClosed,
            color: isConnected ? '#a855f7' : '#64748b',
          },
        };
      });

    const rawNodes: Node[] = visibleFunctions.map((fn) => ({
      id: String(fn.id),
      type: 'functionNode',
      position: { x: 0, y: 0 },
      data: {
        fn,
        isSelected: selectedFn?.id === fn.id,
        isHighlighted: Boolean(selectedFn && connectedIds.has(fn.id) && selectedFn.id !== fn.id),
        isDimmed: Boolean(selectedFn && !connectedIds.has(fn.id)),
      },
    }));

    return {
      initialNodes: getLayoutedElements(rawNodes, rawEdges),
      initialEdges: rawEdges,
    };
  }, [graph.nodes, graph.edges, selectedFn, hideUnrelated, connectedIds]);

  const [nodes, setNodes, onNodesChange] = useNodesState(initialNodes);
  const [edges, setEdges, onEdgesChange] = useEdgesState(initialEdges);

  useEffect(() => {
    setNodes(initialNodes);
    setEdges(initialEdges);
  }, [initialNodes, initialEdges, setNodes, setEdges]);

  const handleNodeClick = useCallback(
    (_: React.MouseEvent, node: Node) => {
      const fn = graph.nodes.find((n) => String(n.id) === node.id) || null;
      setSelectedFn(fn);
      setAiExplanation(fn?.cachedExplanation || null);
      setAiMeta(null);
    },
    [graph.nodes]
  );

  const applyFilters = (next: {
    search?: string;
    language?: string;
    className?: string;
    filePath?: string;
  }) => {
    if (onFilterChange) {
      onFilterChange({
        search: next.search ?? search,
        language: next.language ?? language,
        className: next.className ?? className,
        filePath: next.filePath ?? filePath,
      });
    }
  };

  const handleExplain = async (forceRefresh = false) => {
    if (!selectedFn) return;
    setIsExplaining(true);
    try {
      const res = await projectVisualizerApi.explainFunction(
        graph.project.id,
        selectedFn.id,
        aiMode,
        forceRefresh
      );
      setAiExplanation(res.data.explanation);
      setAiMeta({ cached: res.data.cached, totalTokens: res.data.totalTokens });
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Failed to generate AI explanation');
    } finally {
      setIsExplaining(false);
    }
  };

  const callers = useMemo(
    () =>
      selectedFn
        ? graph.edges.filter((e) => e.targetId === selectedFn.id)
        : [],
    [selectedFn, graph.edges]
  );

  const callees = useMemo(
    () =>
      selectedFn
        ? graph.edges.filter((e) => e.sourceId === selectedFn.id)
        : [],
    [selectedFn, graph.edges]
  );

  return (
    <div className="flex flex-col h-full bg-[#0b1120] text-slate-100">
      {/* Filter Toolbar */}
      <div className="flex flex-wrap items-center gap-2 p-3 bg-[#111827] border-b border-slate-800">
        <div className="relative flex-1 min-w-[200px] max-w-xs">
          <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              applyFilters({ search: e.target.value });
            }}
            placeholder="Search functions or classes..."
            className="w-full pl-8 pr-3 py-1.5 text-xs bg-[#1e293b] border border-slate-700 rounded-lg text-slate-200 focus:outline-none focus:border-indigo-500"
          />
        </div>

        <select
          value={language}
          onChange={(e) => {
            setLanguage(e.target.value);
            applyFilters({ language: e.target.value });
          }}
          className="px-2.5 py-1.5 text-xs bg-[#1e293b] border border-slate-700 rounded-lg text-slate-200"
        >
          <option value="">All Languages</option>
          {graph.availableLanguages.map((l) => (
            <option key={l} value={l}>
              {l}
            </option>
          ))}
        </select>

        <select
          value={className}
          onChange={(e) => {
            setClassName(e.target.value);
            applyFilters({ className: e.target.value });
          }}
          className="px-2.5 py-1.5 text-xs bg-[#1e293b] border border-slate-700 rounded-lg text-slate-200 max-w-[180px]"
        >
          <option value="">All Classes</option>
          {graph.availableClasses.map((c) => (
            <option key={c} value={c}>
              {c}
            </option>
          ))}
        </select>

        <select
          value={filePath}
          onChange={(e) => {
            setFilePath(e.target.value);
            applyFilters({ filePath: e.target.value });
          }}
          className="px-2.5 py-1.5 text-xs bg-[#1e293b] border border-slate-700 rounded-lg text-slate-200 max-w-[200px]"
        >
          <option value="">All Files</option>
          {graph.availableFiles.map((f) => (
            <option key={f} value={f}>
              {f}
            </option>
          ))}
        </select>

        {selectedFn && (
          <button
            onClick={() => setHideUnrelated(!hideUnrelated)}
            className={`flex items-center gap-1.5 px-2.5 py-1.5 text-xs rounded-lg border cursor-pointer ${
              hideUnrelated
                ? 'bg-purple-600/20 border-purple-500 text-purple-300'
                : 'bg-[#1e293b] border-slate-700 text-slate-300'
            }`}
          >
            {hideUnrelated ? <Eye className="w-3.5 h-3.5" /> : <EyeOff className="w-3.5 h-3.5" />}
            <span>{hideUnrelated ? 'Show All' : 'Isolate Connected'}</span>
          </button>
        )}

        {graph.nodes.length > 200 && (
          <span className="text-[11px] text-amber-400 ml-auto">
            Showing first 200 of {graph.nodes.length} nodes. Use filters to narrow down.
          </span>
        )}
      </div>

      {/* Main Canvas + Side Panel */}
      <div className="flex flex-1 overflow-hidden relative">
        <div className="flex-1 h-full">
          {graph.nodes.length === 0 ? (
            <div className="flex flex-col items-center justify-center h-full text-slate-400">
              <Code2 className="w-10 h-10 mb-2 opacity-40" />
              <p className="text-sm font-medium">No functions match the current filters</p>
            </div>
          ) : (
            <ReactFlow
              nodes={nodes}
              edges={edges}
              onNodesChange={onNodesChange}
              onEdgesChange={onEdgesChange}
              onNodeClick={handleNodeClick}
              nodeTypes={nodeTypes}
              fitView
            >
              <Background color="#1e293b" gap={18} />
              <Controls />
              <MiniMap nodeColor="#6366f1" maskColor="rgba(15, 23, 42, 0.7)" />
            </ReactFlow>
          )}
        </div>

        {/* Function Details Side Panel */}
        {selectedFn && (
          <aside className="w-96 bg-[#111827] border-l border-slate-800 p-4 overflow-y-auto flex-shrink-0">
            <div className="flex items-start justify-between gap-2 mb-3">
              <div>
                <h3 className="text-sm font-bold text-white">{selectedFn.name}()</h3>
                <p className="text-xs text-slate-400 break-all">{selectedFn.signature}</p>
              </div>
              <button
                onClick={() => setSelectedFn(null)}
                className="p-1 hover:bg-slate-800 rounded text-slate-400 cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-2 text-xs bg-[#1e293b]/60 p-3 rounded-xl border border-slate-800 mb-4">
              <div>
                <span className="text-slate-400 block">Class</span>
                <span className="text-slate-200 font-medium">{selectedFn.className || 'N/A'}</span>
              </div>
              <div>
                <span className="text-slate-400 block">Language</span>
                <span className="text-slate-200 font-medium">{selectedFn.language}</span>
              </div>
              <div className="col-span-2">
                <span className="text-slate-400 block">File</span>
                <span className="text-slate-200 font-mono text-[11px] break-all">
                  {selectedFn.filePath}:{selectedFn.lineNumber}
                </span>
              </div>
              <div>
                <span className="text-slate-400 block">Incoming Calls</span>
                <span className="text-emerald-400 font-semibold">{selectedFn.incomingCount}</span>
              </div>
              <div>
                <span className="text-slate-400 block">Outgoing Calls</span>
                <span className="text-indigo-400 font-semibold">{selectedFn.outgoingCount}</span>
              </div>
            </div>

            {/* Connected Functions */}
            <div className="space-y-3 mb-4">
              {callers.length > 0 && (
                <div>
                  <h4 className="text-xs font-semibold text-slate-300 flex items-center gap-1 mb-1.5">
                    <ArrowLeft className="w-3.5 h-3.5 text-emerald-400" /> Called By ({callers.length})
                  </h4>
                  <div className="space-y-1">
                    {callers.map((c) => (
                      <div key={c.id} className="text-xs bg-slate-800/70 px-2.5 py-1.5 rounded text-slate-300">
                        {c.sourceName}() <span className="text-slate-500">L{c.lineNumber}</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              {callees.length > 0 && (
                <div>
                  <h4 className="text-xs font-semibold text-slate-300 flex items-center gap-1 mb-1.5">
                    <ArrowRight className="w-3.5 h-3.5 text-indigo-400" /> Calls ({callees.length})
                  </h4>
                  <div className="space-y-1">
                    {callees.map((c) => (
                      <div key={c.id} className="text-xs bg-slate-800/70 px-2.5 py-1.5 rounded text-slate-300">
                        {c.targetName}() <span className="text-slate-500">L{c.lineNumber}</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>

            {/* Source Snippet */}
            {selectedFn.sourceSnippet && (
              <div className="mb-4">
                <h4 className="text-xs font-semibold text-slate-300 mb-1.5">Source Code</h4>
                <pre className="text-[11px] bg-[#0b1120] border border-slate-800 rounded-lg p-2.5 overflow-x-auto text-slate-300 max-h-48">
                  {selectedFn.sourceSnippet}
                </pre>
              </div>
            )}

            {/* Optional Gemini AI Explanation */}
            {!readOnly && (
              <div className="border-t border-slate-800 pt-4">
                <div className="flex items-center justify-between mb-2">
                  <span className="text-xs font-semibold text-indigo-300 flex items-center gap-1.5">
                    <Sparkles className="w-3.5 h-3.5" /> AI Code Assistant
                  </span>
                  <select
                    value={aiMode}
                    onChange={(e) => setAiMode(e.target.value as any)}
                    className="text-[11px] bg-[#1e293b] border border-slate-700 rounded px-2 py-1 text-slate-200"
                  >
                    <option value="FUNCTION">Explain Function</option>
                    <option value="CLASS">Explain Class</option>
                    <option value="FLOW">Explain Calling Flow</option>
                    <option value="ARCHITECTURE">Project Architecture</option>
                  </select>
                </div>

                <div className="flex gap-2">
                  <button
                    onClick={() => handleExplain(false)}
                    disabled={isExplaining}
                    className="flex-1 flex items-center justify-center gap-1.5 px-3 py-2 bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white text-xs font-medium rounded-lg cursor-pointer"
                  >
                    {isExplaining ? (
                      <Loader2 className="w-3.5 h-3.5 animate-spin" />
                    ) : (
                      <Sparkles className="w-3.5 h-3.5" />
                    )}
                    <span>Explain with AI</span>
                  </button>
                  {aiExplanation && (
                    <button
                      onClick={() => handleExplain(true)}
                      disabled={isExplaining}
                      title="Regenerate"
                      className="p-2 bg-slate-800 hover:bg-slate-700 text-slate-300 rounded-lg cursor-pointer"
                    >
                      <RefreshCw className="w-3.5 h-3.5" />
                    </button>
                  )}
                </div>

                {aiExplanation && (
                  <div className="mt-3 p-3 bg-indigo-950/30 border border-indigo-500/30 rounded-xl text-xs text-slate-200 whitespace-pre-wrap leading-relaxed">
                    {aiExplanation}
                    {aiMeta && (
                      <div className="mt-2 pt-2 border-t border-indigo-500/20 text-[10px] text-indigo-300 flex justify-between">
                        <span>{aiMeta.cached ? 'Cached (0 tokens)' : 'Generated'}</span>
                        {aiMeta.totalTokens > 0 && <span>{aiMeta.totalTokens} tokens</span>}
                      </div>
                    )}
                  </div>
                )}
              </div>
            )}
          </aside>
        )}
      </div>
    </div>
  );
};

export default ProjectGraphView;
