import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import {
  Shield, Users, MessageSquare, FileText, Trash2, Eye, X, RefreshCw, Send, LogOut, Bot, Sparkles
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

interface ChatEntry {
  role: 'user' | 'assistant';
  content: string;
}

const PREDEFINED_GROUPS = [
  {
    title: 'USER MANAGEMENT',
    color: 'border-indigo-500/30 bg-indigo-500/5',
    titleColor: 'text-indigo-400',
    items: [
      { label: 'List All Users', prompt: 'List all registered users with their roles, emails, conversation counts, and document counts.' },
      { label: 'User Activity Summary', prompt: 'Which users are most active based on their conversations and uploaded documents?' },
      { label: 'Role Breakdown', prompt: 'Show a breakdown of user roles and total registered accounts in the system.' },
    ],
  },
  {
    title: 'CHAT & CONVERSATION AUDIT',
    color: 'border-sky-500/30 bg-sky-500/5',
    titleColor: 'text-sky-400',
    items: [
      { label: 'All Conversations', prompt: 'List all conversations across all users with their titles, owners, and message counts.' },
      { label: 'Recent Chat Activity', prompt: 'Summarize the most recently updated conversations in the system.' },
      { label: 'Empty or Short Chats', prompt: 'Identify any conversations that have very few messages.' },
    ],
  },
  {
    title: 'DOCUMENTS & SYSTEM HEALTH',
    color: 'border-emerald-500/30 bg-emerald-500/5',
    titleColor: 'text-emerald-400',
    items: [
      { label: 'All Uploaded Documents', prompt: 'List all uploaded documents, their owners, and their processing statuses.' },
      { label: 'Processing Status', prompt: 'Are there any failed or pending documents in the system?' },
      { label: 'Full System Summary', prompt: 'Provide a complete executive summary of DocMind AI system usage, users, chats, and documents.' },
    ],
  },
];

const AdminDashboard: React.FC = () => {
  const { user, logout } = useAuthStore();
  const navigate = useNavigate();

  const [mainView, setMainView] = useState<'chat' | 'manage'>('chat');
  const [manageTab, setManageTab] = useState<'users' | 'conversations' | 'documents'>('users');
  const [stats, setStats] = useState<AdminStats>({ totalUsers: 0, totalConversations: 0, totalDocuments: 0 });
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [conversations, setConversations] = useState<AdminConversation[]>([]);
  const [documents, setDocuments] = useState<AdminDocument[]>([]);
  const [loading, setLoading] = useState(true);

  const [chatHistory, setChatHistory] = useState<ChatEntry[]>([]);
  const [chatInput, setChatInput] = useState('');
  const [chatLoading, setChatLoading] = useState(false);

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

  const sendAdminQuestion = async (question: string) => {
    const q = question.trim();
    if (!q || chatLoading) return;
    setChatHistory((prev) => [...prev, { role: 'user', content: q }]);
    setChatInput('');
    setChatLoading(true);
    try {
      const answer = await adminApi.chat(q);
      setChatHistory((prev) => [...prev, { role: 'assistant', content: answer }]);
    } catch {
      toast.error('Failed to get admin AI response');
    } finally {
      setChatLoading(false);
    }
  };

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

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
    <div className="min-h-screen flex flex-col bg-[#0f172a] text-slate-100">
      {/* Top Navbar */}
      <header className="flex items-center justify-between h-14 px-6 bg-[#111827] border-b border-[#1e293b]">
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 bg-indigo-600 rounded-lg flex items-center justify-center">
            <Shield className="w-4 h-4 text-white" />
          </div>
          <span className="font-bold text-white tracking-tight">DocMind AI</span>
          <span className="text-[11px] font-semibold bg-indigo-500/20 text-indigo-300 border border-indigo-500/30 px-2 py-0.5 rounded-full">
            ADMIN
          </span>
        </div>

        <div className="flex items-center gap-1 bg-[#1e293b] border border-[#334155] rounded-xl p-1">
          <button
            onClick={() => setMainView('chat')}
            className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium cursor-pointer ${
              mainView === 'chat' ? 'bg-indigo-600 text-white' : 'text-slate-400 hover:text-slate-200'
            }`}
          >
            <Sparkles className="w-3.5 h-3.5" />
            Admin AI Chat
          </button>
          <button
            onClick={() => setMainView('manage')}
            className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium cursor-pointer ${
              mainView === 'manage' ? 'bg-indigo-600 text-white' : 'text-slate-400 hover:text-slate-200'
            }`}
          >
            <Users className="w-3.5 h-3.5" />
            Manage Users &amp; Chats
          </button>
          <button
            onClick={() => navigate('/admin/exam-activity')}
            className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-emerald-500/15 text-emerald-300 border border-emerald-500/30 hover:bg-emerald-500/25 cursor-pointer"
          >
            Exam Activity
          </button>
          <button
            onClick={() => navigate('/admin/project-analytics')}
            className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-purple-500/15 text-purple-300 border border-purple-500/30 hover:bg-purple-500/25 cursor-pointer"
          >
            Project Analytics
          </button>
        </div>

        <div className="flex items-center gap-3">
          <span className="text-xs text-slate-400 hidden sm:inline">{user?.username}</span>
          <button
            onClick={handleLogout}
            className="flex items-center gap-1.5 px-3 py-1.5 bg-[#1e293b] hover:bg-red-500/20 hover:text-red-300 border border-[#334155] rounded-lg text-xs cursor-pointer"
          >
            <LogOut className="w-3.5 h-3.5" />
            Logout
          </button>
        </div>
      </header>

      {/* Main Content */}
      {mainView === 'chat' ? (
        <div className="flex-1 flex flex-col max-w-5xl w-full mx-auto p-6 overflow-hidden">
          <div className="flex-1 overflow-y-auto space-y-6 pb-4">
            {chatHistory.length === 0 ? (
              <div className="space-y-6 pt-4">
                <div className="text-center space-y-2">
                  <h2 className="text-xl font-bold text-white">System Administrator AI Assistant</h2>
                  <p className="text-sm text-slate-400">
                    Query live users, conversations, and documents directly from the database. Off-topic questions are restricted.
                  </p>
                </div>

                <div className="space-y-4">
                  {PREDEFINED_GROUPS.map((group) => (
                    <div key={group.title} className={`rounded-2xl border p-4 space-y-3 ${group.color}`}>
                      <p className={`text-xs font-bold tracking-wider ${group.titleColor}`}>{group.title}</p>
                      <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                        {group.items.map((item) => (
                          <button
                            key={item.label}
                            onClick={() => sendAdminQuestion(item.prompt)}
                            className="text-left p-3.5 rounded-xl bg-[#0f172a]/70 hover:bg-[#1e293b] border border-[#334155] transition-all cursor-pointer"
                          >
                            <p className="text-sm font-semibold text-white">{item.label}</p>
                            <p className="text-xs text-slate-400 mt-1 line-clamp-2">{item.prompt}</p>
                          </button>
                        ))}
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            ) : (
              <div className="space-y-4">
                {chatHistory.map((entry, idx) => (
                  <div
                    key={idx}
                    className={`flex gap-3 ${entry.role === 'user' ? 'justify-end' : 'justify-start'}`}
                  >
                    {entry.role === 'assistant' && (
                      <div className="w-8 h-8 rounded-lg bg-indigo-600/20 border border-indigo-500/30 flex items-center justify-center flex-shrink-0">
                        <Bot className="w-4 h-4 text-indigo-400" />
                      </div>
                    )}
                    <div
                      className={`max-w-3xl rounded-2xl px-4 py-3 text-sm ${
                        entry.role === 'user'
                          ? 'bg-indigo-600 text-white'
                          : 'bg-[#1e293b] border border-[#334155] text-slate-100 prose prose-invert prose-sm max-w-none'
                      }`}
                    >
                      {entry.role === 'assistant' ? (
                        <ReactMarkdown remarkPlugins={[remarkGfm]}>{entry.content}</ReactMarkdown>
                      ) : (
                        entry.content
                      )}
                    </div>
                  </div>
                ))}
                {chatLoading && (
                  <div className="flex items-center gap-2 text-xs text-slate-400">
                    <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                    Querying system database...
                  </div>
                )}
              </div>
            )}
          </div>

          {/* Chat Input */}
          <form
            onSubmit={(e) => {
              e.preventDefault();
              sendAdminQuestion(chatInput);
            }}
            className="mt-2 flex items-center gap-2 bg-[#1e293b] border border-[#334155] rounded-2xl p-2"
          >
            <input
              type="text"
              value={chatInput}
              onChange={(e) => setChatInput(e.target.value)}
              placeholder="Ask about DocMind AI users, chats, documents, or system stats..."
              className="flex-1 bg-transparent px-3 py-2 text-sm text-white placeholder-slate-400 focus:outline-none"
            />
            <button
              type="submit"
              disabled={chatLoading || !chatInput.trim()}
              className="p-2.5 bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 rounded-xl text-white cursor-pointer"
            >
              <Send className="w-4 h-4" />
            </button>
          </form>
        </div>
      ) : (
        <div className="max-w-6xl w-full mx-auto p-6 space-y-6">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-bold">System Management</h2>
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
                onClick={() => setManageTab(t)}
                className={`px-4 py-2 rounded-xl text-sm font-medium capitalize cursor-pointer ${
                  manageTab === t ? 'bg-indigo-600 text-white' : 'bg-[#1e293b] text-slate-300 hover:bg-[#334155]'
                }`}
              >
                {t}
              </button>
            ))}
          </div>

          {manageTab === 'users' && (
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

          {manageTab === 'conversations' && (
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

          {manageTab === 'documents' && (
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
  );
};

export default AdminDashboard;
