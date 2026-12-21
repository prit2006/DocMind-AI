export type ProjectStatus = 'UPLOADED' | 'ANALYZING' | 'ANALYZED' | 'FAILED';

export type ComponentType = 'CONTROLLER' | 'SERVICE' | 'REPOSITORY' | 'UTILITY' | 'OTHER';

export interface CodeProject {
  id: number;
  name: string;
  description?: string;
  originalFileName: string;
  fileSizeBytes: number;
  languages?: string;
  status: ProjectStatus;
  totalFiles: number;
  totalClasses: number;
  totalFunctions: number;
  totalCalls: number;
  unresolvedCalls: number;
  architectureSummary?: string;
  lastAnalyzedAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ProjectDashboard {
  totalProjects: number;
  analyzedProjects: number;
  totalFunctions: number;
  totalRelationships: number;
  projects: CodeProject[];
}

export interface ProjectAnalysis {
  id: number;
  projectId: number;
  status: ProjectStatus;
  startedAt: string;
  completedAt?: string;
  durationMs?: number;
  totalFiles: number;
  totalClasses: number;
  totalFunctions: number;
  totalCalls: number;
  unresolvedCalls: number;
  errorMessage?: string;
  fileStatsJson?: string;
}

export interface CodeFunction {
  id: number;
  name: string;
  signature: string;
  className?: string;
  packageName?: string;
  filePath: string;
  language: string;
  lineNumber: number;
  endLineNumber?: number;
  componentType: ComponentType;
  incomingCount: number;
  outgoingCount: number;
  sourceSnippet?: string;
  cachedExplanation?: string;
  explanationUpdatedAt?: string;
}

export interface FunctionCallEdge {
  id: number;
  sourceId: number;
  targetId: number;
  sourceName: string;
  targetName: string;
  targetClassName?: string;
  lineNumber?: number;
  isResolved: boolean;
  callType: string;
}

export interface ProjectGraph {
  project: CodeProject;
  nodes: CodeFunction[];
  edges: FunctionCallEdge[];
  availableLanguages: string[];
  availableClasses: string[];
  availableFiles: string[];
  availablePackages: string[];
}

export interface ExplainFunctionResponse {
  functionId: number;
  mode: string;
  explanation: string;
  cached: boolean;
  totalTokens: number;
}
