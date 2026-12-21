import React, { useEffect, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  FolderGit2,
  Upload,
  Play,
  Trash2,
  Network,
  ArrowLeft,
  RefreshCw,
  CheckCircle2,
  AlertCircle,
  Clock,
  FileCode2,
  GitBranch,
  Layers,
  Loader2,
  X,
} from 'lucide-react';
import toast from 'react-hot-toast';
import { projectVisualizerApi } from '../services/projectVisualizerApi';
import type { CodeProject, ProjectDashboard, ProjectGraph } from '../types/visualizer';
import ProjectGraphView from '../components/visualizer/ProjectGraphView';

const ProjectVisualizerPage: React.FC = () => {
  const navigate = useNavigate();
  const [dashboard, setDashboard] = useState<ProjectDashboard | null>(null);
  const [loading, setLoading] = useState(true);
  const [selectedGraph, setSelectedGraph] = useState<ProjectGraph | null>(null);
  const [analyzingId, setAnalyzingId] = useState<number | null>(null);

  // Upload modal state
  const [isUploadOpen, setIsUploadOpen] = useState(false);
  const [uploadMode, setUploadMode] = useState<'zip' | 'github'>('zip');
  const [githubUrl, setGithubUrl] = useState('');
  const [projectName, setProjectName] = useState('');
  const [description, setDescription] = useState('');
  const [zipFile, setZipFile] = useState<File | null>(null);
  const [reuploadProjectId, setReuploadProjectId] = useState<number | undefined>(undefined);
  const [uploading, setUploading] = useState(false);

  const loadDashboard = useCallback(async () => {
    try {
      setLoading(true);
      const res = await projectVisualizerApi.getDashboard();
      setDashboard(res.data);
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Failed to load projects');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  const handleUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (uploadMode === 'github') {
      if (!githubUrl.trim()) {
        toast.error('Please paste a GitHub repository URL');
        return;
      }
      try {
        setUploading(true);
        await projectVisualizerApi.importFromGitHub(githubUrl.trim(), projectName.trim() || undefined, description.trim() || undefined);
        toast.success('GitHub repository imported!');
        setIsUploadOpen(false);
        setGithubUrl('');
        setProjectName('');
        setDescription('');
        loadDashboard();
      } catch (err: any) {
        toast.error(err?.response?.data?.message || 'GitHub import failed');
      } finally {
        setUploading(false);
      }
      return;
    }

    if (!zipFile || !projectName.trim()) {
      toast.error('Please provide a project name and a .zip file');
      return;
    }
    try {
      setUploading(true);
      await projectVisualizerApi.uploadProject(zipFile, projectName.trim(), description.trim(), reuploadProjectId);
      toast.success(reuploadProjectId ? 'Project updated!' : 'Project uploaded!');
      setIsUploadOpen(false);
      setProjectName('');
      setDescription('');
      setZipFile(null);
      setReuploadProjectId(undefined);
      loadDashboard();
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Upload failed');
    } finally {
      setUploading(false);
    }
  };

  const handleAnalyze = async (project: CodeProject) => {
    try {
      setAnalyzingId(project.id);
      toast.loading(`Analyzing ${project.name}...`, { id: 'analyze-toast' });
      await projectVisualizerApi.analyzeProject(project.id);
      toast.success(`Analysis complete for ${project.name}`, { id: 'analyze-toast' });
      loadDashboard();
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Analysis failed', { id: 'analyze-toast' });
      loadDashboard();
    } finally {
      setAnalyzingId(null);
    }
  };

  const handleOpenGraph = async (projectId: number, filters?: any) => {
    try {
      const res = await projectVisualizerApi.getProjectGraph(projectId, filters);
      setSelectedGraph(res.data);
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Failed to load call graph');
    }
  };

  const handleDelete = async (project: CodeProject) => {
    if (!window.confirm(`Delete project "${project.name}"? This cannot be undone.`)) return;
    try {
      await projectVisualizerApi.deleteProject(project.id);
      toast.success('Project deleted');
      loadDashboard();
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Delete failed');
    }
  };

  if (selectedGraph) {
    return (
      <div className="flex flex-col h-screen bg-[#0b1120] text-slate-100">
        <header className="flex items-center justify-between px-4 py-3 bg-[#111827] border-b border-slate-800">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setSelectedGraph(null)}
              className="flex items-center gap-1.5 px-3 py-1.5 text-xs bg-slate-800 hover:bg-slate-700 rounded-lg cursor-pointer"
            >
              <ArrowLeft className="w-3.5 h-3.5" /> Back to Projects
            </button>
            <div>
              <h1 className="text-sm font-bold text-white">{selectedGraph.project.name}</h1>
              <p className="text-[11px] text-slate-400">
                {selectedGraph.nodes.length} functions • {selectedGraph.edges.length} call relationships
              </p>
            </div>
          </div>
        </header>
        <div className="flex-1 overflow-hidden">
          <ProjectGraphView
            graph={selectedGraph}
            onFilterChange={(filters) => handleOpenGraph(selectedGraph.project.id, filters)}
          />
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#0f172a] text-slate-100 p-6">
      <div className="max-w-7xl mx-auto">
        {/* Header */}
        <div className="flex flex-wrap items-center justify-between gap-4 mb-6">
          <div className="flex items-center gap-3">
            <button
              onClick={() => navigate('/')}
              className="p-2 bg-slate-800 hover:bg-slate-700 rounded-xl text-slate-300 cursor-pointer"
              title="Back to Home"
            >
              <ArrowLeft className="w-4 h-4" />
            </button>
            <div>
              <h1 className="text-xl font-bold text-white flex items-center gap-2">
                <FolderGit2 className="w-5 h-5 text-indigo-400" /> Project Code Visualizer
              </h1>
              <p className="text-xs text-slate-400">
                Upload a Java, TypeScript, or JavaScript project ZIP to explore its function call graph
              </p>
            </div>
          </div>

          <button
            onClick={() => {
              setReuploadProjectId(undefined);
              setProjectName('');
              setDescription('');
              setIsUploadOpen(true);
            }}
            className="flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold rounded-xl shadow-lg shadow-indigo-500/20 cursor-pointer"
          >
            <Upload className="w-4 h-4" /> Upload Project ZIP
          </button>
        </div>

        {/* Stats Cards */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
          <div className="bg-[#111827] border border-slate-800 rounded-2xl p-4">
            <div className="flex items-center justify-between text-slate-400 text-xs mb-1">
              <span>Total Projects</span>
              <FolderGit2 className="w-4 h-4 text-indigo-400" />
            </div>
            <div className="text-2xl font-bold text-white">{dashboard?.totalProjects ?? 0}</div>
          </div>
          <div className="bg-[#111827] border border-slate-800 rounded-2xl p-4">
            <div className="flex items-center justify-between text-slate-400 text-xs mb-1">
              <span>Analyzed Projects</span>
              <CheckCircle2 className="w-4 h-4 text-emerald-400" />
            </div>
            <div className="text-2xl font-bold text-white">{dashboard?.analyzedProjects ?? 0}</div>
          </div>
          <div className="bg-[#111827] border border-slate-800 rounded-2xl p-4">
            <div className="flex items-center justify-between text-slate-400 text-xs mb-1">
              <span>Functions Detected</span>
              <FileCode2 className="w-4 h-4 text-purple-400" />
            </div>
            <div className="text-2xl font-bold text-white">{dashboard?.totalFunctions ?? 0}</div>
          </div>
          <div className="bg-[#111827] border border-slate-800 rounded-2xl p-4">
            <div className="flex items-center justify-between text-slate-400 text-xs mb-1">
              <span>Call Relationships</span>
              <GitBranch className="w-4 h-4 text-amber-400" />
            </div>
            <div className="text-2xl font-bold text-white">{dashboard?.totalRelationships ?? 0}</div>
          </div>
        </div>

        {/* Projects List */}
        {loading ? (
          <div className="flex items-center justify-center py-20 text-slate-400">
            <Loader2 className="w-6 h-6 animate-spin mr-2" /> Loading projects...
          </div>
        ) : !dashboard?.projects.length ? (
          <div className="bg-[#111827] border border-slate-800 rounded-2xl p-12 text-center">
            <Layers className="w-12 h-12 text-slate-600 mx-auto mb-3" />
            <h3 className="text-sm font-semibold text-white mb-1">No projects uploaded yet</h3>
            <p className="text-xs text-slate-400 mb-4">
              Upload a .zip archive of your codebase to generate an interactive function call graph.
            </p>
            <button
              onClick={() => setIsUploadOpen(true)}
              className="px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold rounded-xl cursor-pointer"
            >
              Upload Your First Project
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            {dashboard.projects.map((p) => (
              <div
                key={p.id}
                className="bg-[#111827] border border-slate-800 rounded-2xl p-5 flex flex-col justify-between hover:border-slate-700 transition-colors"
              >
                <div>
                  <div className="flex items-start justify-between gap-2 mb-2">
                    <h3 className="text-sm font-bold text-white truncate">{p.name}</h3>
                    <span
                      className={`text-[10px] font-semibold px-2 py-0.5 rounded-full border ${
                        p.status === 'ANALYZED'
                          ? 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30'
                          : p.status === 'FAILED'
                          ? 'bg-red-500/10 text-red-400 border-red-500/30'
                          : p.status === 'ANALYZING'
                          ? 'bg-amber-500/10 text-amber-400 border-amber-500/30'
                          : 'bg-slate-700/50 text-slate-300 border-slate-600'
                      }`}
                    >
                      {p.status}
                    </span>
                  </div>

                  <p className="text-xs text-slate-400 mb-3 line-clamp-2">
                    {p.description || p.originalFileName}
                  </p>

                  {p.languages && (
                    <div className="text-[11px] text-indigo-300 mb-3 font-medium">{p.languages}</div>
                  )}

                  <div className="grid grid-cols-3 gap-2 text-center bg-[#0f172a] rounded-xl p-2.5 border border-slate-800/80 mb-3">
                    <div>
                      <div className="text-xs font-bold text-white">{p.totalFiles}</div>
                      <div className="text-[10px] text-slate-400">Files</div>
                    </div>
                    <div>
                      <div className="text-xs font-bold text-white">{p.totalFunctions}</div>
                      <div className="text-[10px] text-slate-400">Functions</div>
                    </div>
                    <div>
                      <div className="text-xs font-bold text-white">{p.totalCalls}</div>
                      <div className="text-[10px] text-slate-400">Calls</div>
                    </div>
                  </div>

                  {p.lastAnalyzedAt && (
                    <div className="flex items-center gap-1 text-[10px] text-slate-500 mb-3">
                      <Clock className="w-3 h-3" />
                      Last analyzed: {new Date(p.lastAnalyzedAt).toLocaleString()}
                    </div>
                  )}
                </div>

                <div className="flex items-center gap-2 pt-3 border-t border-slate-800">
                  {p.status === 'ANALYZED' ? (
                    <button
                      onClick={() => handleOpenGraph(p.id)}
                      className="flex-1 flex items-center justify-center gap-1.5 px-3 py-1.5 bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-medium rounded-lg cursor-pointer"
                    >
                      <Network className="w-3.5 h-3.5" /> Open Graph
                    </button>
                  ) : (
                    <button
                      onClick={() => handleAnalyze(p)}
                      disabled={analyzingId === p.id}
                      className="flex-1 flex items-center justify-center gap-1.5 px-3 py-1.5 bg-emerald-600 hover:bg-emerald-500 disabled:opacity-50 text-white text-xs font-medium rounded-lg cursor-pointer"
                    >
                      {analyzingId === p.id ? (
                        <Loader2 className="w-3.5 h-3.5 animate-spin" />
                      ) : (
                        <Play className="w-3.5 h-3.5" />
                      )}
                      <span>Analyze</span>
                    </button>
                  )}

                  <button
                    onClick={() => handleAnalyze(p)}
                    disabled={analyzingId === p.id}
                    title="Re-analyze"
                    className="p-1.5 bg-slate-800 hover:bg-slate-700 text-slate-300 rounded-lg cursor-pointer"
                  >
                    <RefreshCw className={`w-3.5 h-3.5 ${analyzingId === p.id ? 'animate-spin' : ''}`} />
                  </button>

                  <button
                    onClick={() => handleDelete(p)}
                    title="Delete project"
                    className="p-1.5 bg-slate-800 hover:bg-red-500/20 text-slate-400 hover:text-red-400 rounded-lg cursor-pointer"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Upload Modal */}
      {isUploadOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4">
          <div className="bg-[#111827] border border-slate-800 rounded-2xl w-full max-w-md p-6">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-base font-bold text-white">Add Project</h2>
              <button
                onClick={() => setIsUploadOpen(false)}
                className="p-1 text-slate-400 hover:text-white cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="flex gap-2 mb-4 bg-[#0f172a] p-1 rounded-xl border border-slate-800">
              <button
                type="button"
                onClick={() => setUploadMode('zip')}
                className={`flex-1 py-1.5 text-xs font-medium rounded-lg cursor-pointer ${
                  uploadMode === 'zip' ? 'bg-indigo-600 text-white' : 'text-slate-400 hover:text-white'
                }`}
              >
                Upload ZIP
              </button>
              <button
                type="button"
                onClick={() => setUploadMode('github')}
                className={`flex-1 py-1.5 text-xs font-medium rounded-lg cursor-pointer ${
                  uploadMode === 'github' ? 'bg-indigo-600 text-white' : 'text-slate-400 hover:text-white'
                }`}
              >
                GitHub URL
              </button>
            </div>

            <form onSubmit={handleUpload} className="space-y-4">
              {uploadMode === 'github' && (
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">GitHub Repository URL *</label>
                  <input
                    type="url"
                    required
                    value={githubUrl}
                    onChange={(e) => setGithubUrl(e.target.value)}
                    placeholder="https://github.com/owner/repository"
                    className="w-full px-3 py-2 text-xs bg-[#0f172a] border border-slate-700 rounded-xl text-white focus:outline-none focus:border-indigo-500"
                  />
                </div>
              )}
              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">
                  Project Name {uploadMode === 'zip' ? '*' : '(optional)'}
                </label>
                <input
                  type="text"
                  required={uploadMode === 'zip'}
                  value={projectName}
                  onChange={(e) => setProjectName(e.target.value)}
                  placeholder="e.g., DocMind Backend"
                  className="w-full px-3 py-2 text-xs bg-[#0f172a] border border-slate-700 rounded-xl text-white focus:outline-none focus:border-indigo-500"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Description</label>
                <input
                  type="text"
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  placeholder="Optional short description"
                  className="w-full px-3 py-2 text-xs bg-[#0f172a] border border-slate-700 rounded-xl text-white focus:outline-none focus:border-indigo-500"
                />
              </div>
              {uploadMode === 'zip' && (
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">Project Archive (.zip) *</label>
                  <input
                    type="file"
                    accept=".zip"
                    required
                    onChange={(e) => setZipFile(e.target.files?.[0] || null)}
                    className="w-full text-xs text-slate-300 file:mr-3 file:py-1.5 file:px-3 file:rounded-lg file:border-0 file:bg-indigo-600 file:text-white file:text-xs file:cursor-pointer"
                  />
                </div>
              )}
              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setIsUploadOpen(false)}
                  className="px-4 py-2 text-xs bg-slate-800 hover:bg-slate-700 text-slate-300 rounded-xl cursor-pointer"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={uploading}
                  className="flex items-center gap-1.5 px-4 py-2 text-xs bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white font-semibold rounded-xl cursor-pointer"
                >
                  {uploading && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                  <span>Upload</span>
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default ProjectVisualizerPage;
