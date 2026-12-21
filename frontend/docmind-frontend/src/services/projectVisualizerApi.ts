import { api } from './api';
import type { ApiResponse } from '../types';
import type {
  CodeFunction,
  CodeProject,
  ExplainFunctionResponse,
  ProjectAnalysis,
  ProjectDashboard,
  ProjectGraph,
} from '../types/visualizer';

export const projectVisualizerApi = {
  uploadProject: async (
    file: File,
    projectName: string,
    description?: string,
    projectId?: number
  ): Promise<ApiResponse<CodeProject>> => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('projectName', projectName);
    if (description) formData.append('description', description);
    if (projectId) formData.append('projectId', String(projectId));

    const { data } = await api.post<ApiResponse<CodeProject>>('/projects/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },

  importFromGitHub: async (
    githubUrl: string,
    projectName?: string,
    description?: string
  ): Promise<ApiResponse<CodeProject>> => {
    const { data } = await api.post<ApiResponse<CodeProject>>('/projects/import-github', {
      githubUrl,
      projectName,
      description,
    });
    return data;
  },

  getDashboard: async (): Promise<ApiResponse<ProjectDashboard>> => {
    const { data } = await api.get<ApiResponse<ProjectDashboard>>('/projects');
    return data;
  },

  getProject: async (projectId: number): Promise<ApiResponse<CodeProject>> => {
    const { data } = await api.get<ApiResponse<CodeProject>>(`/projects/${projectId}`);
    return data;
  },

  deleteProject: async (projectId: number): Promise<ApiResponse<void>> => {
    const { data } = await api.delete<ApiResponse<void>>(`/projects/${projectId}`);
    return data;
  },

  analyzeProject: async (projectId: number): Promise<ApiResponse<ProjectAnalysis>> => {
    const { data } = await api.post<ApiResponse<ProjectAnalysis>>(`/projects/${projectId}/analyze`);
    return data;
  },

  getLatestAnalysis: async (projectId: number): Promise<ApiResponse<ProjectAnalysis>> => {
    const { data } = await api.get<ApiResponse<ProjectAnalysis>>(`/projects/${projectId}/analysis`);
    return data;
  },

  getProjectGraph: async (
    projectId: number,
    filters?: { language?: string; filePath?: string; className?: string; packageName?: string; search?: string }
  ): Promise<ApiResponse<ProjectGraph>> => {
    const { data } = await api.get<ApiResponse<ProjectGraph>>(`/projects/${projectId}/graph`, {
      params: filters,
    });
    return data;
  },

  explainFunction: async (
    projectId: number,
    functionId: number,
    mode: 'FUNCTION' | 'CLASS' | 'FLOW' | 'ARCHITECTURE' = 'FUNCTION',
    forceRefresh = false
  ): Promise<ApiResponse<ExplainFunctionResponse>> => {
    const { data } = await api.post<ApiResponse<ExplainFunctionResponse>>(
      `/projects/${projectId}/functions/${functionId}/explain`,
      { mode, forceRefresh }
    );
    return data;
  },
};

export const adminProjectAnalyticsApi = {
  getOverview: async (): Promise<ApiResponse<Record<string, number>>> => {
    const { data } = await api.get<ApiResponse<Record<string, number>>>('/admin/project-analytics/overview');
    return data;
  },

  getUsers: async (page = 0, size = 20, search = ''): Promise<ApiResponse<any>> => {
    const { data } = await api.get<ApiResponse<any>>('/admin/project-analytics/users', {
      params: { page, size, search },
    });
    return data;
  },

  getUserDetail: async (userId: number): Promise<ApiResponse<any>> => {
    const { data } = await api.get<ApiResponse<any>>(`/admin/project-analytics/users/${userId}`);
    return data;
  },

  getProjectGraphReadOnly: async (projectId: number): Promise<ApiResponse<ProjectGraph>> => {
    const { data } = await api.get<ApiResponse<ProjectGraph>>(
      `/admin/project-analytics/projects/${projectId}/graph`
    );
    return data;
  },

  getActivity: async (page = 0, size = 20): Promise<ApiResponse<any>> => {
    const { data } = await api.get<ApiResponse<any>>('/admin/project-analytics/activity', {
      params: { page, size },
    });
    return data;
  },
};
