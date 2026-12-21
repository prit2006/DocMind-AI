import React, { useEffect, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  ArrowLeft,
  Search,
  Users,
  FolderGit2,
  CheckCircle2,
  AlertTriangle,
  Sparkles,
  Network,
  Loader2,
  X,
} from 'lucide-react';
import toast from 'react-hot-toast';
import { adminProjectAnalyticsApi } from '../services/projectVisualizerApi';
import type { ProjectGraph } from '../types/visualizer';
import ProjectGraphView from '../components/visualizer/ProjectGraphView';

const AdminProjectAnalyticsPage: React.FC = () => {
  const navigate = useNavigate();
  const [overview, setOverview] = useState<Record<string, number>>({});
  const [users, setUsers] = useState<any[]>([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [selectedUserDetail, setSelectedUserDetail] = useState<any | null>(null);
  const [readOnlyGraph, setReadOnlyGraph] = useState<ProjectGraph | null>(null);

  const loadData = useCallback(async () => {
    try {
      setLoading(true);
      const [ovRes, usersRes] = await Promise.all([
        adminProjectAnalyticsApi.getOverview(),
        adminProjectAnalyticsApi.getUsers(0, 50, search),
      ]);
      setOverview(ovRes.data || {});
      setUsers(usersRes.data?.content || []);
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Failed to load admin project analytics');
    } finally {
      setLoading(false);
    }
  }, [search]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleSelectUser = async (userId: number) => {
    try {
      const res = await adminProjectAnalyticsApi.getUserDetail(userId);
      setSelectedUserDetail(res.data);
    } catch (err: any) {
      toast.error('Failed to load user details');
    }
  };

  const handleInspectGraph = async (projectId: number) => {
    try {
      const res = await adminProjectAnalyticsApi.getProjectGraphReadOnly(projectId);
      setReadOnlyGraph(res.data);
    } catch (err: any) {
      toast.error('Failed to load project graph');
    }
  };

  if (readOnlyGraph) {
    return (
      <div className="flex flex-col h-screen bg-[#0b1120] text-slate-100">
        <header className="flex items-center justify-between px-4 py-3 bg-[#111827] border-b border-slate-800">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setReadOnlyGraph(null)}
              className="flex items-center gap-1.5 px-3 py-1.5 text-xs bg-slate-800 hover:bg-slate-700 rounded-lg cursor-pointer"
            >
              <ArrowLeft className="w-3.5 h-3.5" /> Back to Admin Analytics
            </button>
            <div>
              <h1 className="text-sm font-bold text-white">
                {readOnlyGraph.project.name} <span className="text-xs text-amber-400">(Read-Only Admin View)</span>
              </h1>
              <p className="text-[11px] text-slate-400">
                {readOnlyGraph.nodes.length} functions • {readOnlyGraph.edges.length} relationships
              </p>
            </div>
          </div>
        </header>
        <div className="flex-1 overflow-hidden">
          <ProjectGraphView graph={readOnlyGraph} readOnly />
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#0f172a] text-slate-100 p-6">
      <div className="max-w-7xl mx-auto">
        <div className="flex items-center gap-3 mb-6">
          <button
            onClick={() => navigate('/admin')}
            className="p-2 bg-slate-800 hover:bg-slate-700 rounded-xl text-slate-300 cursor-pointer"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div>
            <h1 className="text-xl font-bold text-white">Admin → Project Analytics</h1>
            <p className="text-xs text-slate-400">
              Monitor project uploads, AST analysis metrics, failures, and Gemini usage across all users
            </p>
          </div>
        </div>

        {/* Overview Cards */}
        <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-5 gap-3 mb-6">
          <div className="bg-[#111827] border border-slate-800 rounded-xl p-4">
            <div className="text-xs text-slate-400 flex items-center justify-between">
              <span>Registered Users</span>
              <Users className="w-4 h-4 text-indigo-400" />
            </div>
            <div className="text-xl font-bold text-white mt-1">{overview.totalRegisteredUsers ?? 0}</div>
            <div className="text-[10px] text-slate-500">{overview.usersWithProjects ?? 0} uploaded projects</div>
          </div>
          <div className="bg-[#111827] border border-slate-800 rounded-xl p-4">
            <div className="text-xs text-slate-400 flex items-center justify-between">
              <span>Uploaded Projects</span>
              <FolderGit2 className="w-4 h-4 text-purple-400" />
            </div>
            <div className="text-xl font-bold text-white mt-1">{overview.totalUploadedProjects ?? 0}</div>
            <div className="text-[10px] text-emerald-400">{overview.totalAnalyzedProjects ?? 0} analyzed</div>
          </div>
          <div className="bg-[#111827] border border-slate-800 rounded-xl p-4">
            <div className="text-xs text-slate-400 flex items-center justify-between">
              <span>Functions / Calls</span>
              <CheckCircle2 className="w-4 h-4 text-emerald-400" />
            </div>
            <div className="text-xl font-bold text-white mt-1">{overview.totalFunctionsDetected ?? 0}</div>
            <div className="text-[10px] text-slate-400">{overview.totalFunctionRelationships ?? 0} relationships</div>
          </div>
          <div className="bg-[#111827] border border-slate-800 rounded-xl p-4">
            <div className="text-xs text-slate-400 flex items-center justify-between">
              <span>Analysis Failures</span>
              <AlertTriangle className="w-4 h-4 text-red-400" />
            </div>
            <div className="text-xl font-bold text-white mt-1">{overview.totalAnalysisFailures ?? 0}</div>
          </div>
          <div className="bg-[#111827] border border-slate-800 rounded-xl p-4">
            <div className="text-xs text-slate-400 flex items-center justify-between">
              <span>Gemini Usage</span>
              <Sparkles className="w-4 h-4 text-amber-400" />
            </div>
            <div className="text-xl font-bold text-white mt-1">{overview.totalGeminiRequests ?? 0}</div>
            <div className="text-[10px] text-slate-400">{overview.totalGeminiTokens ?? 0} tokens</div>
          </div>
        </div>

        {/* Searchable User Table */}
        <div className="bg-[#111827] border border-slate-800 rounded-2xl overflow-hidden">
          <div className="p-4 border-b border-slate-800 flex items-center justify-between gap-4">
            <h2 className="text-sm font-bold text-white">User-Wise Project Management</h2>
            <div className="relative w-64">
              <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search by username or email..."
                className="w-full pl-8 pr-3 py-1.5 text-xs bg-[#0f172a] border border-slate-700 rounded-lg text-white focus:outline-none focus:border-indigo-500"
              />
            </div>
          </div>

          {loading ? (
            <div className="flex items-center justify-center py-12 text-slate-400 text-xs">
              <Loader2 className="w-4 h-4 animate-spin mr-2" /> Loading users...
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-[#0f172a] text-slate-400 border-b border-slate-800">
                  <tr>
                    <th className="px-4 py-3">ID</th>
                    <th className="px-4 py-3">User</th>
                    <th className="px-4 py-3">Email</th>
                    <th className="px-4 py-3">Uploaded</th>
                    <th className="px-4 py-3">Analyzed</th>
                    <th className="px-4 py-3">Functions</th>
                    <th className="px-4 py-3">Calls</th>
                    <th className="px-4 py-3">Last Analysis</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {users.map((u) => (
                    <tr
                      key={u.userId}
                      onClick={() => handleSelectUser(u.userId)}
                      className="hover:bg-slate-800/40 cursor-pointer transition-colors"
                    >
                      <td className="px-4 py-3 text-slate-400">#{u.userId}</td>
                      <td className="px-4 py-3 font-medium text-white">{u.username}</td>
                      <td className="px-4 py-3 text-slate-300">{u.email}</td>
                      <td className="px-4 py-3">{u.totalUploadedProjects}</td>
                      <td className="px-4 py-3 text-emerald-400">{u.totalAnalyzedProjects}</td>
                      <td className="px-4 py-3">{u.totalDetectedFunctions}</td>
                      <td className="px-4 py-3">{u.totalFunctionRelationships}</td>
                      <td className="px-4 py-3 text-slate-400">
                        {u.lastAnalysisDate ? new Date(u.lastAnalysisDate).toLocaleDateString() : '—'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>

      {/* User Detail Modal */}
      {selectedUserDetail && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4">
          <div className="bg-[#111827] border border-slate-800 rounded-2xl w-full max-w-3xl max-h-[85vh] overflow-y-auto p-6">
            <div className="flex items-start justify-between mb-4">
              <div>
                <h2 className="text-base font-bold text-white">{selectedUserDetail.username}</h2>
                <p className="text-xs text-slate-400">
                  {selectedUserDetail.email} • Gemini Requests: {selectedUserDetail.geminiRequests} ({selectedUserDetail.geminiTokens} tokens)
                </p>
              </div>
              <button
                onClick={() => setSelectedUserDetail(null)}
                className="p-1 text-slate-400 hover:text-white cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <h3 className="text-xs font-semibold text-slate-300 mb-2">Uploaded Projects</h3>
            <div className="space-y-2 mb-4">
              {selectedUserDetail.projects?.length === 0 ? (
                <p className="text-xs text-slate-500">No projects uploaded.</p>
              ) : (
                selectedUserDetail.projects.map((p: any) => (
                  <div
                    key={p.id}
                    className="flex items-center justify-between bg-[#0f172a] border border-slate-800 rounded-xl p-3"
                  >
                    <div>
                      <div className="text-xs font-bold text-white">{p.name}</div>
                      <div className="text-[11px] text-slate-400">
                        {p.languages || 'Unknown'} • {p.totalFiles} files • {p.totalFunctions} functions • {p.totalCalls} calls
                      </div>
                    </div>
                    {p.status === 'ANALYZED' && (
                      <button
                        onClick={() => handleInspectGraph(p.id)}
                        className="flex items-center gap-1 px-3 py-1.5 bg-indigo-600 hover:bg-indigo-500 text-white text-xs rounded-lg cursor-pointer"
                      >
                        <Network className="w-3.5 h-3.5" /> Inspect Graph
                      </button>
                    )}
                  </div>
                ))
              )}
            </div>

            {selectedUserDetail.analysisFailures?.length > 0 && (
              <div>
                <h3 className="text-xs font-semibold text-red-400 mb-2">Analysis Failures</h3>
                <div className="space-y-1.5">
                  {selectedUserDetail.analysisFailures.map((f: any) => (
                    <div key={f.id} className="text-xs bg-red-950/30 border border-red-500/30 rounded-lg p-2.5 text-red-300">
                      {f.errorMessage || 'Unknown error'}
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
};

export default AdminProjectAnalyticsPage;
