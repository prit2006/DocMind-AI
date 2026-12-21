import { api } from './api';

export interface AdminStats {
  totalUsers: number;
  totalConversations: number;
  totalDocuments: number;
}

export interface AdminUser {
  id: number;
  username: string;
  email: string;
  role: 'USER' | 'ADMIN';
}

export interface AdminConversation {
  id: string;
  title: string;
  username: string;
  userId: number;
  createdAt: string;
  updatedAt: string;
}

export interface AdminMessage {
  id: number;
  content: string;
  messageType: 'USER' | 'ASSISTANT' | 'SYSTEM';
  createdAt: string;
}

export interface AdminDocument {
  id: string;
  fileName: string;
  status: string;
  username: string;
  createdAt: string;
}

export const adminApi = {
  getStats: async (): Promise<AdminStats> => {
    const res = await api.get<AdminStats>('/admin/stats');
    return res.data;
  },
  getUsers: async (): Promise<AdminUser[]> => {
    const res = await api.get<AdminUser[]>('/admin/users');
    return res.data;
  },
  deleteUser: async (userId: number): Promise<void> => {
    await api.delete(`/admin/users/${userId}`);
  },
  getUserConversations: async (userId: number): Promise<AdminConversation[]> => {
    const res = await api.get<AdminConversation[]>(`/admin/users/${userId}/conversations`);
    return res.data;
  },
  getAllConversations: async (): Promise<AdminConversation[]> => {
    const res = await api.get<AdminConversation[]>('/admin/conversations');
    return res.data;
  },
  getConversationMessages: async (conversationId: string): Promise<AdminMessage[]> => {
    const res = await api.get<AdminMessage[]>(`/admin/conversations/${conversationId}/messages`);
    return res.data;
  },
  deleteConversation: async (conversationId: string): Promise<void> => {
    await api.delete(`/admin/conversations/${conversationId}`);
  },
  getAllDocuments: async (): Promise<AdminDocument[]> => {
    const res = await api.get<AdminDocument[]>('/admin/documents');
    return res.data;
  },
  deleteDocument: async (documentId: string): Promise<void> => {
    await api.delete(`/admin/documents/${documentId}`);
  },
  chat: async (question: string): Promise<string> => {
    const res = await api.post<{ answer: string }>('/admin/chat', { question });
    return res.data.answer;
  },
};
