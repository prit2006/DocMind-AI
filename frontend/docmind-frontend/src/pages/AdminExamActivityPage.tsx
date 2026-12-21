import React, { useEffect, useState } from 'react';
import { ArrowLeft, Search, Users, BookOpen, CheckSquare, Clock, Layers, Award, FileText, CheckCircle, Eye, X } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import { adminExamApi } from '../services/examPrepApi';

const AdminExamActivityPage: React.FC = () => {
  const navigate = useNavigate();
  const [overview, setOverview] = useState<any>({});
  const [students, setStudents] = useState<any[]>([]);
  const [search, setSearch] = useState('');
  const [selectedStudent, setSelectedStudent] = useState<any | null>(null);
  const [subjects, setSubjects] = useState<Record<string, number>>({});
  const [topics, setTopics] = useState<any[]>([]);
  const [days, setDays] = useState(30);
  const [performance, setPerformance] = useState<any>({});

  const loadData = async () => {
    try {
      const [ov, st, sub, top, perf] = await Promise.all([
        adminExamApi.getOverview(),
        adminExamApi.getStudents(search),
        adminExamApi.getSubjects(),
        adminExamApi.getTopics(),
        adminExamApi.getPerformance(days),
      ]);
      setOverview(ov.data || {});
      setStudents(st.data || []);
      setSubjects(sub.data || {});
      setTopics(top.data || []);
      setPerformance(perf.data || {});
    } catch {
      toast.error('Failed to load admin exam analytics');
    }
  };

  useEffect(() => {
    loadData();
  }, [days]);

  const handleViewDetails = async (userId: number) => {
    try {
      const res = await adminExamApi.getStudentDetails(userId);
      setSelectedStudent(res.data);
    } catch {
      toast.error('Failed to load student details');
    }
  };

  const statCards = [
    { label: 'Total Students', value: overview.totalStudents ?? 0, icon: <Users className="w-4 h-4 text-indigo-400" /> },
    { label: 'Exam Prep Sessions', value: overview.totalExamPrepSessions ?? 0, icon: <BookOpen className="w-4 h-4 text-blue-400" /> },
    { label: 'Quizzes Generated', value: overview.totalQuizzesGenerated ?? 0, icon: <CheckSquare className="w-4 h-4 text-emerald-400" /> },
    { label: 'Quiz Attempts', value: overview.totalQuizAttempts ?? 0, icon: <CheckCircle className="w-4 h-4 text-teal-400" /> },
    { label: 'Mock Tests Attempted', value: overview.totalMockTestsAttempted ?? 0, icon: <Clock className="w-4 h-4 text-amber-400" /> },
    { label: 'Flashcard Decks', value: overview.totalFlashcardDecks ?? 0, icon: <Layers className="w-4 h-4 text-purple-400" /> },
    { label: 'Answer Evaluations', value: overview.totalAnswerEvaluations ?? 0, icon: <Award className="w-4 h-4 text-pink-400" /> },
    { label: 'Revision Notes', value: overview.totalRevisionNotes ?? 0, icon: <FileText className="w-4 h-4 text-cyan-400" /> },
    { label: 'Study Tasks Done', value: overview.totalStudyTasksCompleted ?? 0, icon: <CheckCircle className="w-4 h-4 text-lime-400" /> },
  ];

  return (
    <div className="min-h-screen bg-[#0f172a] text-slate-100 p-6 space-y-6">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-4">
          <button onClick={() => navigate('/admin')} className="p-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300">
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div>
            <h1 className="text-2xl font-bold text-white">Exam Activity Management</h1>
            <p className="text-xs text-slate-400">Monitor student exam preparation, quizzes, mock tests, and topic performance</p>
          </div>
        </div>
        <select
          value={days}
          onChange={(e) => setDays(Number(e.target.value))}
          className="bg-slate-800 border border-slate-700 rounded-xl px-3 py-2 text-sm text-white"
        >
          <option value={1}>Today</option>
          <option value={7}>Last 7 Days</option>
          <option value={30}>Last 30 Days</option>
        </select>
      </div>

      {/* Overview Stats */}
      <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-5 gap-4">
        {statCards.map((c) => (
          <div key={c.label} className="bg-slate-900 border border-slate-800 rounded-2xl p-4 space-y-1">
            <div className="flex items-center justify-between">
              <span className="text-xs text-slate-400">{c.label}</span>
              {c.icon}
            </div>
            <p className="text-2xl font-bold text-white">{c.value}</p>
          </div>
        ))}
      </div>

      {/* Student Activity Table */}
      <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-4">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <h2 className="text-lg font-semibold text-white">Student Activity</h2>
          <div className="flex gap-2">
            <div className="relative">
              <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
              <input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search student or email..."
                className="bg-slate-800 border border-slate-700 rounded-xl pl-9 pr-3 py-2 text-sm text-white"
              />
            </div>
            <button onClick={loadData} className="px-4 py-2 bg-indigo-600 rounded-xl text-sm font-medium">
              Search
            </button>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="text-xs text-slate-400 border-b border-slate-800">
              <tr>
                <th className="py-3 px-2">Student</th>
                <th className="py-3 px-2">Email</th>
                <th className="py-3 px-2">Activities</th>
                <th className="py-3 px-2">Quizzes</th>
                <th className="py-3 px-2">Mock Tests</th>
                <th className="py-3 px-2">Avg Quiz</th>
                <th className="py-3 px-2">Avg Mock</th>
                <th className="py-3 px-2">Decks</th>
                <th className="py-3 px-2">Notes</th>
                <th className="py-3 px-2">Last Active</th>
                <th className="py-3 px-2">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800/60">
              {students.map((s) => (
                <tr key={s.userId} className="hover:bg-slate-800/30">
                  <td className="py-3 px-2 font-medium text-white">{s.studentName}</td>
                  <td className="py-3 px-2 text-slate-400">{s.email}</td>
                  <td className="py-3 px-2">{s.totalActivities}</td>
                  <td className="py-3 px-2">{s.quizzesAttempted}</td>
                  <td className="py-3 px-2">{s.mockTestsAttempted}</td>
                  <td className="py-3 px-2 text-indigo-400">{Math.round(s.averageQuizScore ?? 0)}%</td>
                  <td className="py-3 px-2 text-emerald-400">{Math.round(s.averageMockTestScore ?? 0)}%</td>
                  <td className="py-3 px-2">{s.flashcardDecks}</td>
                  <td className="py-3 px-2">{s.revisionNotes}</td>
                  <td className="py-3 px-2 text-xs text-slate-400">
                    {s.lastActive ? new Date(s.lastActive).toLocaleDateString() : '—'}
                  </td>
                  <td className="py-3 px-2">
                    <button
                      onClick={() => handleViewDetails(s.userId)}
                      className="inline-flex items-center gap-1 px-3 py-1 bg-indigo-600/20 text-indigo-300 rounded-lg text-xs hover:bg-indigo-600/30"
                    >
                      <Eye className="w-3 h-3" /> View Details
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Analytics Summary */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-3">
          <h3 className="font-semibold text-white">Activity in Last {days} Days</h3>
          <p className="text-3xl font-bold text-indigo-400">{performance.totalInPeriod ?? 0}</p>
        </div>
        <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-3">
          <h3 className="font-semibold text-white">Most Practiced Subjects</h3>
          {Object.entries(subjects).slice(0, 5).map(([sub, count]) => (
            <div key={sub} className="flex justify-between text-sm">
              <span className="text-slate-300">{sub}</span>
              <span className="text-indigo-400 font-semibold">{count}</span>
            </div>
          ))}
        </div>
        <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-3">
          <h3 className="font-semibold text-white">Most Difficult Topics</h3>
          {topics.slice(0, 5).map((t) => (
            <div key={t.id} className="flex justify-between text-sm">
              <span className="text-slate-300">{t.subject} — {t.topic}</span>
              <span className="text-red-400 font-semibold">{t.accuracyPercentage}%</span>
            </div>
          ))}
        </div>
      </div>

      {/* Student Details Modal */}
      {selectedStudent && (
        <div className="fixed inset-0 bg-black/70 flex items-center justify-center p-4 z-50">
          <div className="bg-slate-900 border border-slate-700 rounded-2xl max-w-3xl w-full max-h-[85vh] overflow-y-auto p-6 space-y-4">
            <div className="flex justify-between items-center border-b border-slate-800 pb-3">
              <div>
                <h3 className="text-lg font-bold text-white">{selectedStudent.student?.username}</h3>
                <p className="text-xs text-slate-400">{selectedStudent.student?.email}</p>
              </div>
              <button onClick={() => setSelectedStudent(null)} className="p-2 rounded-lg bg-slate-800 text-slate-300">
                <X className="w-4 h-4" />
              </button>
            </div>
            <div className="grid grid-cols-2 md:grid-cols-4 gap-3 text-xs">
              <div className="bg-slate-800 p-3 rounded-xl">Sessions: {selectedStudent.sessions?.length ?? 0}</div>
              <div className="bg-slate-800 p-3 rounded-xl">Quizzes: {selectedStudent.quizAttempts?.length ?? 0}</div>
              <div className="bg-slate-800 p-3 rounded-xl">Mock Tests: {selectedStudent.mockTestAttempts?.length ?? 0}</div>
              <div className="bg-slate-800 p-3 rounded-xl">Evaluations: {selectedStudent.evaluations?.length ?? 0}</div>
            </div>
            <div className="space-y-2">
              <h4 className="text-sm font-semibold text-indigo-400">Activity History</h4>
              {(selectedStudent.activities || []).slice(0, 20).map((a: any) => (
                <div key={a.id} className="flex justify-between text-xs bg-slate-800/60 p-2.5 rounded-lg">
                  <span>{a.activityTitle} ({a.status})</span>
                  <span className="text-slate-400">{new Date(a.createdAt).toLocaleString()}</span>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default AdminExamActivityPage;
