import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Shield, Users, MessageSquare, FileText, Trash2, ArrowLeft, Eye, X, RefreshCw
} from 'lucide-react';
import toast from 'react-hot-toast';
import { useAuthStore } from '../store/authStore';
import {
  adminApi,
  type AdminStats,
  type AdminUser,
  type AdminConversation,
  type AdminMessage,
  type AdminDocument,
} from '../services/adminApi';

const AdminDashboard: React.FC = () => {
  const { user } = useAuthStore();
  const navigate = useNavigate();

  const [tab, setTab] = useState<'users' | 'conversations' | 'documents'>('users');
  const [stats, setStats] = useState<AdminStats>({ totalUsers: 0, totalConversations: 0, totalDocuments: 0 });
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [conversations, setConversations] = useState<AdminConversation[]>([]);
  const [documents, setDocuments] = useState<AdminDocument[]>([]);
  const [loading, setLoading] = useState(true);

  const [selectedUser, setSelectedUser] = useState<AdminUser | null>(null);
  const [userChats, setUserChats] = useState<AdminConversation[]>([]);
  const [activeConv, setActiveConv] = useState<AdminConversation | null>(null);
  const [messages, setMessages] = useState<AdminMessage[]>([]);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [s, u, c, d] = await Promise.all([
        adminApi.getStats(),
        adminApi.getUsers(),
        adminApi.getAllConversations(),
        adminApi.getAllDocuments(),
      ]);
      setStats(s);
      setUsers(u);
      setConversations(c);
      setDocuments(d);
    } catch {
      toast.error('Failed to load admin data');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (user?.role !== 'ADMIN') {
      navigate('/', { replace: true });
      return;
    }
    loadAll();
  }, [user, navigate]);

  const handleDeleteUser = async (u: AdminUser) => {
    if (!confirm(`Delete user "${u.username}" and all their chats & documents?`)) return;
    try {
      await adminApi.deleteUser(u.id);
      toast.success(`Deleted user ${u.username}`);
      loadAll();
    } catch {
      toast.error('Cannot delete user');
    }
  };

  const handleViewUserChats = async (u: AdminUser) => {
    setSelectedUser(u);
    setActiveConv(null);
    setMessages([]);
    try {
      const list = await adminApi.getUserConversations(u.id);
      setUserChats(list);
    } catch {
      toast.error('Failed to load user chats');
    }
  };

  const handleViewMessages = async (conv: AdminConversation) => {
    setActiveConv(conv);
    try {
      const msgs = await adminApi.getConversationMessages(conv.id);
      setMessages(msgs);
    } catch {
      toast.error('Failed to load messages');
    }
  };

  const handleDeleteConversation = async (convId: string) => {
    if (!confirm('Delete this conversation and all its messages?')) return;
    try {
      await adminApi.deleteConversation(convId);
      toast.success('Conversation deleted');
      setUserChats((prev) => prev.filter((c) => c.id !== convId));
      if (activeConv?.id === convId) {
        setActiveConv(null);
        setMessages([]);
      }
      loadAll();
    } catch {
      toast.error('Failed to delete conversation');
    }
  };

  const handleDeleteDocument = async (docId: string) => {
    if (!confirm('Delete this document?')) return;
    try {
      await adminApi.deleteDocument(docId);
      toast.success('Document deleted');
      loadAll();
    } catch {
      toast.error('Failed to delete document');
    }
  };

  return (
    <div className="min-h-screen bg-[#0f172a] text-slate-100 p-6">
      <div className="max-w-6xl mx-auto space-y-6">
        {/* Header */}
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-3">
            <button
              onClick={() => navigate('/')}
              className="p-2 bg-[#1e293b] hover:bg-[#334155] rounded-xl border border-[#334155] cursor-pointer"
              title="Back to App"
            >
              <ArrowLeft className="w-4 h-4" />
            </button>
            <div className="flex items-center gap-2">
              <Shield className="w-6 h-6 text-indigo-400" />
              <h1 className="text-xl font-bold">DocMind AI — Admin Dashboard</h1>
            </div>
          </div>
          <button
            onClick={loadAll}
            disabled={loading}
            className="flex items-center gap-2 px-3 py-2 bg-[#1e293b] hover:bg-[#334155] rounded-xl border border-[#334155] text-sm cursor-pointer"
          >
            <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
            Refresh
          </button>
        </div>

        {/* Stats */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div className="bg-[#1e293b] border border-[#334155] rounded-2xl p-4 flex items-center gap-4">
            <Users className="w-8 h-8 text-indigo-400" />
            <div>
              <p className="text-xs text-slate-400">Total Users</p>
              <p className="text-2xl font-bold">{stats.totalUsers}</p>
            </div>
          </div>
          <div className="bg-[#1e293b] border border-[#334155] rounded-2xl p-4 flex items-center gap-4">
            <MessageSquare className="w-8 h-8 text-emerald-400" />
            <div>
              <p className="text-xs text-slate-400">Total Conversations</p>
              <p className="text-2xl font-bold">{stats.totalConversations}</p>
            </div>
          </div>
          <div className="bg-[#1e293b] border border-[#334155] rounded-2xl p-4 flex items-center gap-4">
            <FileText className="w-8 h-8 text-amber-400" />
            <div>
              <p className="text-xs text-slate-400">Total Documents</p>
              <p className="text-2xl font-bold">{stats.totalDocuments}</p>
            </div>
          </div>
        </div>

        {/* Tabs */}
        <div className="flex gap-2 border-b border-[#334155] pb-2">
          {(['users', 'conversations', 'documents'] as const).map((t) => (
            <button
              key={t}
              onClick={() => setTab(t)}
              className={`px-4 py-2 rounded-xl text-sm font-medium capitalize cursor-pointer ${
                tab === t ? 'bg-indigo-600 text-white' : 'bg-[#1e293b] text-slate-300 hover:bg-[#334155]'
              }`}
            >
              {t}
            </button>
          ))}
        </div>

        {/* Users Tab */}
        {tab === 'users' && (
          <div className="bg-[#1e293b] border border-[#334155] rounded-2xl overflow-hidden">
            <table className="w-full text-sm text-left">
              <thead className="bg-[#111827] text-slate-400 text-xs uppercase">
                <tr>
                  <th className="px-4 py-3">ID</th>
                  <th className="px-4 py-3">Username</th>
                  <th className="px-4 py-3">Email</th>
                  <th className="px-4 py-3">Role</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#334155]">
                {users.map((u) => (
                  <tr key={u.id} className="hover:bg-[#0f172a]/40">
                    <td className="px-4 py-3">{u.id}</td>
                    <td className="px-4 py-3 font-medium">{u.username}</td>
                    <td className="px-4 py-3 text-slate-400">{u.email}</td>
                    <td className="px-4 py-3">
                      <span className={`px-2 py-0.5 rounded-full text-xs ${u.role === 'ADMIN' ? 'bg-indigo-500/20 text-indigo-300' : 'bg-slate-700 text-slate-300'}`}>
                        {u.role}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-right space-x-2">
                      <button
                        onClick={() => handleViewUserChats(u)}
                        className="inline-flex items-center gap-1 px-2.5 py-1 bg-indigo-600/20 hover:bg-indigo-600/40 text-indigo-300 rounded-lg text-xs cursor-pointer"
                      >
                        <Eye className="w-3.5 h-3.5" /> Chats
                      </button>
                      {u.username !== 'Admin@2006' && (
                        <button
                          onClick={() => handleDeleteUser(u)}
                          className="inline-flex items-center gap-1 px-2.5 py-1 bg-red-600/20 hover:bg-red-600/40 text-red-300 rounded-lg text-xs cursor-pointer"
                        >
                          <Trash2 className="w-3.5 h-3.5" /> Delete
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* Conversations Tab */}
        {tab === 'conversations' && (
          <div className="bg-[#1e293b] border border-[#334155] rounded-2xl overflow-hidden">
            <table className="w-full text-sm text-left">
              <thead className="bg-[#111827] text-slate-400 text-xs uppercase">
                <tr>
                  <th className="px-4 py-3">Title</th>
                  <th className="px-4 py-3">User</th>
                  <th className="px-4 py-3">Updated</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#334155]">
                {conversations.map((c) => (
                  <tr key={c.id} className="hover:bg-[#0f172a]/40">
                    <td className="px-4 py-3 font-medium">{c.title}</td>
                    <td className="px-4 py-3 text-slate-300">{c.username}</td>
                    <td className="px-4 py-3 text-slate-400 text-xs">{c.updatedAt}</td>
                    <td className="px-4 py-3 text-right space-x-2">
                      <button
                        onClick={() => handleViewMessages(c)}
                        className="inline-flex items-center gap-1 px-2.5 py-1 bg-indigo-600/20 hover:bg-indigo-600/40 text-indigo-300 rounded-lg text-xs cursor-pointer"
                      >
                        <Eye className="w-3.5 h-3.5" /> View
                      </button>
                      <button
                        onClick={() => handleDeleteConversation(c.id)}
                        className="inline-flex items-center gap-1 px-2.5 py-1 bg-red-600/20 hover:bg-red-600/40 text-red-300 rounded-lg text-xs cursor-pointer"
                      >
                        <Trash2 className="w-3.5 h-3.5" /> Delete
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* Documents Tab */}
        {tab === 'documents' && (
          <div className="bg-[#1e293b] border border-[#334155] rounded-2xl overflow-hidden">
            <table className="w-full text-sm text-left">
              <thead className="bg-[#111827] text-slate-400 text-xs uppercase">
                <tr>
                  <th className="px-4 py-3">File Name</th>
                  <th className="px-4 py-3">Owner</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#334155]">
                {documents.map((d) => (
                  <tr key={d.id} className="hover:bg-[#0f172a]/40">
                    <td className="px-4 py-3 font-medium">{d.fileName}</td>
                    <td className="px-4 py-3 text-slate-300">{d.username}</td>
                    <td className="px-4 py-3 text-xs">{d.status}</td>
                    <td className="px-4 py-3 text-right">
                      <button
                        onClick={() => handleDeleteDocument(d.id)}
                        className="inline-flex items-center gap-1 px-2.5 py-1 bg-red-600/20 hover:bg-red-600/40 text-red-300 rounded-lg text-xs cursor-pointer"
                      >
                        <Trash2 className="w-3.5 h-3.5" /> Delete
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* User Chats Modal */}
        {selectedUser && (
          <div className="fixed inset-0 bg-black/60 flex items-center justify-center p-4 z-50">
            <div className="bg-[#1e293b] border border-[#334155] rounded-2xl max-w-2xl w-full p-5 space-y-4 max-h-[80vh] overflow-y-auto">
              <div className="flex items-center justify-between">
                <h2 className="font-bold text-lg">Chats for {selectedUser.username}</h2>
                <button onClick={() => setSelectedUser(null)} className="p-1 hover:bg-[#334155] rounded-lg cursor-pointer">
                  <X className="w-5 h-5" />
                </button>
              </div>
              {userChats.length === 0 ? (
                <p className="text-sm text-slate-400">No conversations found.</p>
              ) : (
                <div className="space-y-2">
                  {userChats.map((c) => (
                    <div key={c.id} className="flex items-center justify-between bg-[#0f172a] p-3 rounded-xl border border-[#334155]">
                      <span className="text-sm font-medium">{c.title}</span>
                      <div className="space-x-2">
                        <button
                          onClick={() => handleViewMessages(c)}
                          className="px-2.5 py-1 bg-indigo-600/20 text-indigo-300 rounded-lg text-xs cursor-pointer"
                        >
                          Messages
                        </button>
                        <button
                          onClick={() => handleDeleteConversation(c.id)}
                          className="px-2.5 py-1 bg-red-600/20 text-red-300 rounded-lg text-xs cursor-pointer"
                        >
                          Delete
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}

        {/* Conversation Messages Modal */}
        {activeConv && (
          <div className="fixed inset-0 bg-black/60 flex items-center justify-center p-4 z-50">
            <div className="bg-[#1e293b] border border-[#334155] rounded-2xl max-w-2xl w-full p-5 space-y-4 max-h-[80vh] overflow-y-auto">
              <div className="flex items-center justify-between">
                <h2 className="font-bold text-lg">{activeConv.title}</h2>
                <button onClick={() => setActiveConv(null)} className="p-1 hover:bg-[#334155] rounded-lg cursor-pointer">
                  <X className="w-5 h-5" />
                </button>
              </div>
              <div className="space-y-3">
                {messages.map((m) => (
                  <div
                    key={m.id}
                    className={`p-3 rounded-xl text-sm ${
                      m.messageType === 'USER' ? 'bg-indigo-600/20 border border-indigo-500/30' : 'bg-[#0f172a] border border-[#334155]'
                    }`}
                  >
                    <p className="text-[10px] uppercase text-slate-400 mb-1">{m.messageType}</p>
                    <p className="whitespace-pre-wrap">{m.content}</p>
                  </div>
                ))}
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default AdminDashboard;
