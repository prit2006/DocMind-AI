import React, { useEffect, useState } from 'react';
import {
  BookOpen, HelpCircle, FileText, CheckSquare, Clock, Layers,
  Award, Zap, Calendar, TrendingDown, Activity, ArrowLeft, Loader2,
  CheckCircle, RotateCw, Flag, Trash2
} from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import { examPrepApi } from '../services/examPrepApi';
import { useDocumentStore } from '../store/documentStore';

type TabKey =
  | 'prep'
  | 'questions'
  | 'revision'
  | 'quiz'
  | 'mock'
  | 'flashcards'
  | 'evaluator'
  | 'lastminute'
  | 'planner'
  | 'weaktopics'
  | 'activity';

const TABS: Array<{ key: TabKey; label: string; icon: React.ReactNode }> = [
  { key: 'prep', label: 'AI Exam Prep', icon: <BookOpen className="w-4 h-4" /> },
  { key: 'questions', label: 'Important Questions', icon: <HelpCircle className="w-4 h-4" /> },
  { key: 'revision', label: 'Quick Revision', icon: <FileText className="w-4 h-4" /> },
  { key: 'quiz', label: 'Quiz Generator', icon: <CheckSquare className="w-4 h-4" /> },
  { key: 'mock', label: 'Mock Tests', icon: <Clock className="w-4 h-4" /> },
  { key: 'flashcards', label: 'Flashcards', icon: <Layers className="w-4 h-4" /> },
  { key: 'evaluator', label: 'Answer Evaluator', icon: <Award className="w-4 h-4" /> },
  { key: 'lastminute', label: 'Last-Minute Revision', icon: <Zap className="w-4 h-4" /> },
  { key: 'planner', label: 'Study Planner', icon: <Calendar className="w-4 h-4" /> },
  { key: 'weaktopics', label: 'Weak Topics', icon: <TrendingDown className="w-4 h-4" /> },
  { key: 'activity', label: 'My Activity', icon: <Activity className="w-4 h-4" /> },
];

const ExamPrepPage: React.FC = () => {
  const navigate = useNavigate();
  const { documents, fetchDocuments } = useDocumentStore();
  const [activeTab, setActiveTab] = useState<TabKey>('prep');
  const [loading, setLoading] = useState(false);

  // Shared form state
  const [documentId, setDocumentId] = useState('');
  const [subject, setSubject] = useState('');
  const [chapter, setChapter] = useState('');
  const [difficulty, setDifficulty] = useState('MEDIUM');

  // Data states
  const [sessions, setSessions] = useState<any[]>([]);
  const [questions, setQuestions] = useState<any[]>([]);
  const [marks, setMarks] = useState(4);
  const [notes, setNotes] = useState<any[]>([]);
  const [quizzes, setQuizzes] = useState<any[]>([]);
  const [activeQuiz, setActiveQuiz] = useState<any | null>(null);
  const [quizIndex, setQuizIndex] = useState(0);
  const [quizAnswers, setQuizAnswers] = useState<Record<number, number>>({});
  const [quizResult, setQuizResult] = useState<any | null>(null);

  const [mockTests, setMockTests] = useState<any[]>([]);
  const [activeMock, setActiveMock] = useState<{ attemptId: number; test: any; questions: any[] } | null>(null);
  const [mockIndex, setMockIndex] = useState(0);
  const [mockAnswers, setMockAnswers] = useState<Record<number, { selectedOptionIndex?: number; descriptiveAnswer?: string; markedForReview: boolean }>>({});
  const [mockSecondsLeft, setMockSecondsLeft] = useState(0);
  const [mockResult, setMockResult] = useState<any | null>(null);

  const [decks, setDecks] = useState<any[]>([]);
  const [activeDeck, setActiveDeck] = useState<any | null>(null);
  const [cardIndex, setCardIndex] = useState(0);
  const [flipped, setFlipped] = useState(false);

  const [evalQuestion, setEvalQuestion] = useState('');
  const [evalAnswer, setEvalAnswer] = useState('');
  const [evalMaxMarks, setEvalMaxMarks] = useState(10);
  const [evaluations, setEvaluations] = useState<any[]>([]);

  const [plans, setPlans] = useState<any[]>([]);
  const [planTitle, setPlanTitle] = useState('');
  const [examDate, setExamDate] = useState('');
  const [dailyHours, setDailyHours] = useState(2);
  const [planTopic, setPlanTopic] = useState('');

  const [weakData, setWeakData] = useState<any>({ weakTopics: [], strongTopics: [] });
  const [activities, setActivities] = useState<any[]>([]);
  const [dashboardStats, setDashboardStats] = useState<any>({});

  useEffect(() => {
    fetchDocuments();
    loadTabData('prep');
  }, []);

  // Mock test countdown timer
  useEffect(() => {
    if (!activeMock || mockSecondsLeft <= 0) return;
    const timer = setInterval(() => {
      setMockSecondsLeft((prev) => {
        if (prev <= 1) {
          clearInterval(timer);
          handleSubmitMockTest(true);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => clearInterval(timer);
  }, [activeMock]);

  const loadTabData = async (tab: TabKey) => {
    try {
      if (tab === 'prep') {
        const res = await examPrepApi.getSessions();
        setSessions(res.data?.content || []);
      } else if (tab === 'questions') {
        const res = await examPrepApi.getImportantQuestions();
        setQuestions(res.data?.content || []);
      } else if (tab === 'revision' || tab === 'lastminute') {
        const res = await examPrepApi.getRevisionNotes();
        setNotes(res.data?.content || []);
      } else if (tab === 'quiz') {
        const res = await examPrepApi.getQuizzes();
        setQuizzes(res.data?.content || []);
      } else if (tab === 'mock') {
        const res = await examPrepApi.getMockTests();
        setMockTests(res.data?.content || []);
      } else if (tab === 'flashcards') {
        const res = await examPrepApi.getFlashcardDecks();
        setDecks(res.data?.content || []);
      } else if (tab === 'evaluator') {
        const res = await examPrepApi.getEvaluations();
        setEvaluations(res.data?.content || []);
      } else if (tab === 'planner') {
        const res = await examPrepApi.getStudyPlans();
        setPlans(res.data || []);
      } else if (tab === 'weaktopics') {
        const res = await examPrepApi.getWeakTopics();
        setWeakData(res.data || { weakTopics: [], strongTopics: [] });
      } else if (tab === 'activity') {
        const [actRes, dashRes] = await Promise.all([examPrepApi.getActivities(), examPrepApi.getDashboard()]);
        setActivities(actRes.data?.content || []);
        setDashboardStats(dashRes.data || {});
      }
    } catch {
      toast.error('Failed to load data');
    }
  };

  const handleTabChange = (tab: TabKey) => {
    setActiveTab(tab);
    loadTabData(tab);
  };

  const confirmDelete = () =>
    window.confirm("Are you sure you want to delete this? You can't get this item back.");

  const requireSubject = () => {
    if (!subject.trim()) {
      toast.error('Please enter a subject');
      return false;
    }
    return true;
  };

  const handleGeneratePrep = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!requireSubject()) return;
    setLoading(true);
    try {
      const res = await examPrepApi.generateSession({ documentId: documentId || undefined, subject, chapter, difficulty });
      setSessions((prev) => [res.data, ...prev]);
      toast.success('Exam prep session generated!');
    } catch {
      toast.error('Failed to generate exam prep');
    } finally {
      setLoading(false);
    }
  };

  const handleGenerateQuestions = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!requireSubject()) return;
    setLoading(true);
    try {
      const res = await examPrepApi.generateImportantQuestions({
        documentId: documentId || undefined,
        subject,
        chapter,
        marks,
        questionType: marks <= 4 ? 'SHORT' : 'LONG',
        difficulty,
        count: 5,
      });
      setQuestions((prev) => [...(res.data || []), ...prev]);
      toast.success('Important questions generated!');
    } catch {
      toast.error('Failed to generate questions');
    } finally {
      setLoading(false);
    }
  };

  const handleGenerateNote = async (noteType: 'QUICK_REVISION' | 'LAST_MINUTE') => {
    if (!requireSubject()) return;
    setLoading(true);
    try {
      const res = await examPrepApi.generateRevisionNote({
        documentId: documentId || undefined,
        subject,
        chapter,
        topic: chapter,
        noteType,
      });
      setNotes((prev) => [res.data, ...prev]);
      toast.success('Revision notes generated!');
    } catch {
      toast.error('Failed to generate notes');
    } finally {
      setLoading(false);
    }
  };

  const handleGenerateQuiz = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!requireSubject()) return;
    setLoading(true);
    try {
      const res = await examPrepApi.generateQuiz({
        documentId: documentId || undefined,
        subject,
        topic: chapter,
        difficulty,
        numQuestions: 5,
      });
      setQuizzes((prev) => [res.data, ...prev]);
      setActiveQuiz(res.data);
      setQuizIndex(0);
      setQuizAnswers({});
      setQuizResult(null);
      toast.success('Quiz ready!');
    } catch {
      toast.error('Failed to generate quiz');
    } finally {
      setLoading(false);
    }
  };

  const handleSubmitQuiz = async () => {
    if (!activeQuiz) return;
    setLoading(true);
    try {
      const res = await examPrepApi.submitQuizAttempt(activeQuiz.id, quizAnswers, 120);
      setQuizResult(res.data);
      toast.success(`Quiz submitted! Score: ${res.data.score}%`);
    } catch {
      toast.error('Failed to submit quiz');
    } finally {
      setLoading(false);
    }
  };

  const handleGenerateMockTest = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!requireSubject()) return;
    setLoading(true);
    try {
      const res = await examPrepApi.generateMockTest({
        documentId: documentId || undefined,
        subject,
        durationMinutes: 15,
        totalMarks: 20,
        mcqCount: 5,
        descriptiveCount: 2,
      });
      setMockTests((prev) => [res.data, ...prev]);
      toast.success('Mock test created!');
    } catch {
      toast.error('Failed to create mock test');
    } finally {
      setLoading(false);
    }
  };

  const handleStartMockTest = async (test: any) => {
    try {
      const res = await examPrepApi.startMockTest(test.id);
      const parsedQuestions = JSON.parse(test.questionsJson || '[]');
      setActiveMock({ attemptId: res.data.id, test, questions: parsedQuestions });
      setMockIndex(0);
      setMockAnswers({});
      setMockResult(null);
      setMockSecondsLeft((test.durationMinutes || 15) * 60);
    } catch {
      toast.error('Failed to start mock test');
    }
  };

  const handleSubmitMockTest = async (timedOut = false) => {
    if (!activeMock) return;
    const answersList = activeMock.questions.map((q: any) => ({
      questionIndex: q.index,
      selectedOptionIndex: mockAnswers[q.index]?.selectedOptionIndex,
      descriptiveAnswer: mockAnswers[q.index]?.descriptiveAnswer,
      markedForReview: !!mockAnswers[q.index]?.markedForReview,
    }));
    const spent = (activeMock.test.durationMinutes || 15) * 60 - mockSecondsLeft;
    try {
      const res = await examPrepApi.submitMockTest(activeMock.attemptId, answersList, spent, timedOut);
      setMockResult(res.data);
      setActiveMock(null);
      toast.success(timedOut ? 'Time expired! Mock test auto-submitted.' : 'Mock test submitted!');
    } catch {
      toast.error('Failed to submit mock test');
    }
  };

  const handleGenerateFlashcards = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!requireSubject()) return;
    setLoading(true);
    try {
      const res = await examPrepApi.generateFlashcards({
        documentId: documentId || undefined,
        subject,
        topic: chapter,
        count: 8,
      });
      setDecks((prev) => [res.data, ...prev]);
      setActiveDeck(res.data);
      setCardIndex(0);
      setFlipped(false);
      toast.success('Flashcards generated!');
    } catch {
      toast.error('Failed to generate flashcards');
    } finally {
      setLoading(false);
    }
  };

  const handleEvaluateAnswer = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!requireSubject() || !evalQuestion.trim() || !evalAnswer.trim()) {
      toast.error('Please fill in subject, question, and your answer');
      return;
    }
    setLoading(true);
    try {
      const res = await examPrepApi.evaluateAnswer({
        documentId: documentId || undefined,
        subject,
        questionText: evalQuestion,
        studentAnswer: evalAnswer,
        maxMarks: evalMaxMarks,
      });
      setEvaluations((prev) => [res.data, ...prev]);
      toast.success('Answer evaluated!');
    } catch {
      toast.error('Failed to evaluate answer');
    } finally {
      setLoading(false);
    }
  };

  const handleCreatePlan = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!requireSubject() || !planTitle.trim() || !examDate) {
      toast.error('Please fill in title, subject, and exam date');
      return;
    }
    setLoading(true);
    try {
      const res = await examPrepApi.createStudyPlan({
        title: planTitle,
        subject,
        examDate,
        dailyTargetHours: dailyHours,
        tasks: planTopic ? [{ chapter: chapter || 'Chapter 1', topic: planTopic }] : [],
      });
      setPlans((prev) => [res.data, ...prev]);
      setPlanTitle('');
      setPlanTopic('');
      toast.success('Study plan created!');
    } catch {
      toast.error('Failed to create study plan');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#0f172a] text-slate-100 flex flex-col">
      {/* Top Header */}
      <header className="border-b border-slate-800 bg-slate-900/80 px-6 py-4 flex items-center justify-between">
        <div className="flex items-center gap-4">
          <button
            onClick={() => navigate('/')}
            className="p-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300 transition"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div>
            <h1 className="text-xl font-bold text-white">Exam Preparation Suite</h1>
            <p className="text-xs text-slate-400">AI-powered study tools grounded in your uploaded documents</p>
          </div>
        </div>
      </header>

      <div className="flex flex-1 overflow-hidden">
        {/* Left Navigation */}
        <aside className="w-64 border-r border-slate-800 bg-slate-900/50 p-4 space-y-1 overflow-y-auto">
          {TABS.map((t) => (
            <button
              key={t.key}
              onClick={() => handleTabChange(t.key)}
              className={`w-full flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition ${activeTab === t.key
                ? 'bg-indigo-600 text-white shadow-lg shadow-indigo-500/20'
                : 'text-slate-400 hover:bg-slate-800 hover:text-slate-200'
                }`}
            >
              {t.icon}
              {t.label}
            </button>
          ))}
        </aside>

        {/* Main Content */}
        <main className="flex-1 p-6 overflow-y-auto space-y-6">
          {/* Shared Context Selector */}
          {!['weaktopics', 'activity'].includes(activeTab) && (
            <div className="bg-slate-900/70 border border-slate-800 rounded-2xl p-4 grid grid-cols-1 md:grid-cols-4 gap-4">
              <div>
                <label className="block text-xs text-slate-400 mb-1">Document (Optional)</label>
                <select
                  value={documentId}
                  onChange={(e) => setDocumentId(e.target.value)}
                  className="w-full bg-slate-800 border border-slate-700 rounded-xl px-3 py-2 text-sm text-white"
                >
                  <option value="">All My Documents</option>
                  {documents.map((d) => (
                    <option key={d.id} value={d.id}>{d.filename}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs text-slate-400 mb-1">Subject *</label>
                <input
                  value={subject}
                  onChange={(e) => setSubject(e.target.value)}
                  placeholder="e.g. Operating Systems"
                  className="w-full bg-slate-800 border border-slate-700 rounded-xl px-3 py-2 text-sm text-white"
                />
              </div>
              <div>
                <label className="block text-xs text-slate-400 mb-1">Chapter / Topic</label>
                <input
                  value={chapter}
                  onChange={(e) => setChapter(e.target.value)}
                  placeholder="e.g. Deadlocks"
                  className="w-full bg-slate-800 border border-slate-700 rounded-xl px-3 py-2 text-sm text-white"
                />
              </div>
              <div>
                <label className="block text-xs text-slate-400 mb-1">Difficulty</label>
                <select
                  value={difficulty}
                  onChange={(e) => setDifficulty(e.target.value)}
                  className="w-full bg-slate-800 border border-slate-700 rounded-xl px-3 py-2 text-sm text-white"
                >
                  <option value="EASY">Easy</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="HARD">Hard</option>
                </select>
              </div>
            </div>
          )}

          {/* A. AI Exam Prep */}
          {activeTab === 'prep' && (
            <div className="space-y-6">
              <form onSubmit={handleGeneratePrep}>
                <button
                  disabled={loading}
                  className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-500 rounded-xl text-sm font-semibold flex items-center gap-2 disabled:opacity-50"
                >
                  {loading && <Loader2 className="w-4 h-4 animate-spin" />}
                  Generate Exam Prep Guide
                </button>
              </form>
              <div className="space-y-4">
                {sessions.map((s) => (
                  <div key={s.id} className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-3">
                    <div className="flex justify-between items-center">
                      <h3 className="font-semibold text-indigo-400">{s.subject} {s.chapter ? `— ${s.chapter}` : ''}</h3>
                      <div className="flex items-center gap-2">
                        <span className="text-xs px-2 py-1 rounded-full bg-slate-800 text-slate-300">{s.difficulty}</span>
                        <button
                          type="button"
                          onClick={async () => {
                            if (!confirmDelete()) return;
                            await examPrepApi.deleteSession(s.id);
                            setSessions((prev) => prev.filter((item) => item.id !== s.id));
                            toast.success('Deleted');
                          }}
                          className="p-1.5 rounded-lg text-slate-400 hover:text-red-400 hover:bg-red-500/10"
                          title="Delete"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </div>
                    <div className="prose prose-invert prose-sm max-w-none">
                      <ReactMarkdown remarkPlugins={[remarkGfm]}>{s.generatedContent}</ReactMarkdown>
                    </div>
                    {s.sourceReferences && (
                      <p className="text-xs text-slate-500 pt-2 border-t border-slate-800">Sources: {s.sourceReferences}</p>
                    )}
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* B. Important Questions */}
          {activeTab === 'questions' && (
            <div className="space-y-6">
              <form onSubmit={handleGenerateQuestions} className="flex items-center gap-4">
                <select
                  value={marks}
                  onChange={(e) => setMarks(Number(e.target.value))}
                  className="bg-slate-800 border border-slate-700 rounded-xl px-3 py-2 text-sm"
                >
                  <option value={2}>2 Marks (Short)</option>
                  <option value={4}>4 Marks (Short)</option>
                  <option value={7}>7 Marks (Long)</option>
                  <option value={10}>10 Marks (Long)</option>
                </select>
                <button
                  disabled={loading}
                  className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-500 rounded-xl text-sm font-semibold flex items-center gap-2 disabled:opacity-50"
                >
                  {loading && <Loader2 className="w-4 h-4 animate-spin" />}
                  Generate Important Questions
                </button>
              </form>
              <div className="space-y-4">
                {questions.map((q) => (
                  <div key={q.id} className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-2">
                    <div className="flex justify-between items-center">
                      <span className="text-xs font-semibold px-2.5 py-1 rounded-full bg-indigo-500/20 text-indigo-300">
                        {q.marks} Marks • {q.questionType} • {q.difficulty}
                      </span>
                      <div className="flex items-center gap-2">
                        <span className="text-xs text-slate-500">{q.subject}</span>
                        <button
                          type="button"
                          onClick={async () => {
                            if (!confirmDelete()) return;
                            await examPrepApi.deleteImportantQuestion(q.id);
                            setQuestions((prev) => prev.filter((item) => item.id !== q.id));
                            toast.success('Deleted');
                          }}
                          className="p-1.5 rounded-lg text-slate-400 hover:text-red-400 hover:bg-red-500/10"
                          title="Delete"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </div>
                    <h4 className="font-medium text-white">{q.questionText}</h4>
                    <p className="text-sm text-slate-300 whitespace-pre-line">{q.answerText}</p>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* C & H. Quick Revision & Last-Minute Revision */}
          {(activeTab === 'revision' || activeTab === 'lastminute') && (
            <div className="space-y-6">
              <button
                disabled={loading}
                onClick={() => handleGenerateNote(activeTab === 'lastminute' ? 'LAST_MINUTE' : 'QUICK_REVISION')}
                className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-500 rounded-xl text-sm font-semibold flex items-center gap-2 disabled:opacity-50"
              >
                {loading && <Loader2 className="w-4 h-4 animate-spin" />}
                {activeTab === 'lastminute' ? 'Generate Last-Minute Revision' : 'Generate Quick Revision Notes'}
              </button>
              <div className="space-y-4">
                {notes
                  .filter((n) => (activeTab === 'lastminute' ? n.noteType === 'LAST_MINUTE' : n.noteType === 'QUICK_REVISION'))
                  .map((n) => (
                    <div key={n.id} className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-3">
                      <div className="flex justify-between items-center">
                        <h3 className="text-lg font-semibold text-indigo-400">{n.title}</h3>
                        <button
                          type="button"
                          onClick={async () => {
                            if (!confirmDelete()) return;
                            await examPrepApi.deleteRevisionNote(n.id);
                            setNotes((prev) => prev.filter((item) => item.id !== n.id));
                            toast.success('Deleted');
                          }}
                          className="p-1.5 rounded-lg text-slate-400 hover:text-red-400 hover:bg-red-500/10"
                          title="Delete"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                      <div className="prose prose-invert prose-sm max-w-none">
                        <ReactMarkdown remarkPlugins={[remarkGfm]}>{n.content}</ReactMarkdown>
                      </div>
                      {n.keyTakeaways && (
                        <div className="bg-slate-800/60 p-3 rounded-xl">
                          <h4 className="text-xs font-semibold text-emerald-400 mb-1">Key Takeaways</h4>
                          <div className="prose prose-invert prose-xs max-w-none">
                            <ReactMarkdown remarkPlugins={[remarkGfm]}>{n.keyTakeaways}</ReactMarkdown>
                          </div>
                        </div>
                      )}
                      {n.formulas && n.formulas !== 'N/A' && (
                        <div className="bg-slate-800/60 p-3 rounded-xl">
                          <h4 className="text-xs font-semibold text-amber-400 mb-1">Important Formulas</h4>
                          <p className="text-sm text-slate-300 whitespace-pre-line">{n.formulas}</p>
                        </div>
                      )}
                    </div>
                  ))}
              </div>
            </div>
          )}

          {/* D. AI Quiz Generator */}
          {activeTab === 'quiz' && (
            <div className="space-y-6">
              <form onSubmit={handleGenerateQuiz}>
                <button
                  disabled={loading}
                  className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-500 rounded-xl text-sm font-semibold flex items-center gap-2 disabled:opacity-50"
                >
                  {loading && <Loader2 className="w-4 h-4 animate-spin" />}
                  Generate 5-Question Quiz
                </button>
              </form>

              {activeQuiz && !quizResult && activeQuiz.questions?.length > 0 && (
                <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 space-y-4">
                  <div className="flex justify-between text-xs text-slate-400">
                    <span>{activeQuiz.title}</span>
                    <span>Question {quizIndex + 1} of {activeQuiz.questions.length}</span>
                  </div>
                  {(() => {
                    const q = activeQuiz.questions[quizIndex];
                    const opts: string[] = JSON.parse(q.optionsJson || '[]');
                    return (
                      <div className="space-y-3">
                        <h3 className="text-base font-medium text-white">{q.questionText}</h3>
                        <div className="space-y-2">
                          {opts.map((opt, idx) => (
                            <button
                              key={idx}
                              onClick={() => setQuizAnswers((prev) => ({ ...prev, [q.id]: idx }))}
                              className={`w-full text-left px-4 py-3 rounded-xl border text-sm transition ${quizAnswers[q.id] === idx
                                ? 'bg-indigo-600/20 border-indigo-500 text-white'
                                : 'bg-slate-800/60 border-slate-700 text-slate-300 hover:bg-slate-800'
                                }`}
                            >
                              {opt}
                            </button>
                          ))}
                        </div>
                      </div>
                    );
                  })()}
                  <div className="flex justify-between pt-4">
                    <button
                      disabled={quizIndex === 0}
                      onClick={() => setQuizIndex((i) => i - 1)}
                      className="px-4 py-2 rounded-xl bg-slate-800 text-sm disabled:opacity-40"
                    >
                      Previous
                    </button>
                    {quizIndex < activeQuiz.questions.length - 1 ? (
                      <button
                        onClick={() => setQuizIndex((i) => i + 1)}
                        className="px-4 py-2 rounded-xl bg-indigo-600 text-sm"
                      >
                        Next
                      </button>
                    ) : (
                      <button
                        onClick={handleSubmitQuiz}
                        className="px-5 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-sm font-semibold"
                      >
                        Submit Quiz
                      </button>
                    )}
                  </div>
                </div>
              )}

              {quizResult && (
                <div className="bg-emerald-950/30 border border-emerald-500/30 rounded-2xl p-6 space-y-2">
                  <h3 className="text-lg font-bold text-emerald-400">Quiz Score: {quizResult.score}%</h3>
                  <p className="text-sm text-slate-300">
                    Correct: {quizResult.correctCount} / {quizResult.totalQuestions}
                  </p>
                </div>
              )}

              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {quizzes.filter(Boolean).map((qz) => (
                  <div key={qz.id} className="bg-slate-900 border border-slate-800 rounded-xl p-4 flex justify-between items-center">
                    <div>
                      <h4 className="font-medium text-white">{qz?.title || 'Untitled Quiz'}</h4>
                      <p className="text-xs text-slate-400">{qz?.subject} • {qz?.totalQuestions ?? 0} Qs • {qz?.difficulty}</p>
                    </div>
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => { setActiveQuiz(qz); setQuizIndex(0); setQuizAnswers({}); setQuizResult(null); }}
                        className="px-3 py-1.5 bg-indigo-600 rounded-lg text-xs font-medium"
                      >
                        Take Quiz
                      </button>
                      <button
                        type="button"
                        onClick={async () => {
                          if (!confirmDelete()) return;
                          await examPrepApi.deleteQuiz(qz.id);
                          setQuizzes((prev) => prev.filter((item) => item.id !== qz.id));
                          if (activeQuiz?.id === qz.id) setActiveQuiz(null);
                          toast.success('Deleted');
                        }}
                        className="p-1.5 rounded-lg text-slate-400 hover:text-red-400 hover:bg-red-500/10"
                        title="Delete"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* E. Mock Tests */}
          {activeTab === 'mock' && (
            <div className="space-y-6">
              <form onSubmit={handleGenerateMockTest}>
                <button
                  disabled={loading}
                  className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-500 rounded-xl text-sm font-semibold flex items-center gap-2 disabled:opacity-50"
                >
                  {loading && <Loader2 className="w-4 h-4 animate-spin" />}
                  Generate Mock Test (15m • 20 Marks)
                </button>
              </form>

              {activeMock && (
                <div className="bg-slate-900 border border-slate-800 rounded-2xl p-6 space-y-4">
                  <div className="flex justify-between items-center border-b border-slate-800 pb-3">
                    <h3 className="font-semibold text-white">{activeMock.test.title}</h3>
                    <span className="px-3 py-1 rounded-full bg-red-500/20 text-red-300 text-sm font-mono">
                      {Math.floor(mockSecondsLeft / 60)}:{String(mockSecondsLeft % 60).padStart(2, '0')}
                    </span>
                  </div>
                  {(() => {
                    const q = activeMock.questions[mockIndex];
                    if (!q) return null;
                    const ans = mockAnswers[q.index] || { markedForReview: false };
                    return (
                      <div className="space-y-3">
                        <div className="flex justify-between text-xs text-slate-400">
                          <span>Question {mockIndex + 1} of {activeMock.questions.length} ({q.type} • {q.marks} Marks)</span>
                          <button
                            onClick={() =>
                              setMockAnswers((p) => ({ ...p, [q.index]: { ...ans, markedForReview: !ans.markedForReview } }))
                            }
                            className={`flex items-center gap-1 ${ans.markedForReview ? 'text-amber-400' : 'text-slate-400'}`}
                          >
                            <Flag className="w-3 h-3" /> {ans.markedForReview ? 'Marked' : 'Mark for Review'}
                          </button>
                        </div>
                        <p className="font-medium text-white">{q.questionText}</p>
                        {q.type === 'MCQ' ? (
                          <div className="space-y-2">
                            {(q.options || []).map((opt: string, idx: number) => (
                              <button
                                key={idx}
                                onClick={() =>
                                  setMockAnswers((p) => ({ ...p, [q.index]: { ...ans, selectedOptionIndex: idx } }))
                                }
                                className={`w-full text-left px-4 py-2.5 rounded-xl border text-sm ${ans.selectedOptionIndex === idx
                                  ? 'bg-indigo-600/20 border-indigo-500 text-white'
                                  : 'bg-slate-800/60 border-slate-700 text-slate-300'
                                  }`}
                              >
                                {opt}
                              </button>
                            ))}
                          </div>
                        ) : (
                          <textarea
                            rows={4}
                            value={ans.descriptiveAnswer || ''}
                            onChange={(e) =>
                              setMockAnswers((p) => ({ ...p, [q.index]: { ...ans, descriptiveAnswer: e.target.value } }))
                            }
                            placeholder="Write your descriptive answer here..."
                            className="w-full bg-slate-800 border border-slate-700 rounded-xl p-3 text-sm text-white"
                          />
                        )}
                      </div>
                    );
                  })()}
                  <div className="flex justify-between pt-3">
                    <button
                      disabled={mockIndex === 0}
                      onClick={() => setMockIndex((i) => i - 1)}
                      className="px-4 py-2 rounded-xl bg-slate-800 text-sm disabled:opacity-40"
                    >
                      Previous
                    </button>
                    <div className="flex gap-2">
                      {mockIndex < activeMock.questions.length - 1 && (
                        <button
                          onClick={() => setMockIndex((i) => i + 1)}
                          className="px-4 py-2 rounded-xl bg-indigo-600 text-sm"
                        >
                          Next
                        </button>
                      )}
                      <button
                        onClick={() => handleSubmitMockTest(false)}
                        className="px-5 py-2 rounded-xl bg-emerald-600 text-sm font-semibold"
                      >
                        Submit Mock Test
                      </button>
                    </div>
                  </div>
                </div>
              )}

              {mockResult && (
                <div className="bg-emerald-950/30 border border-emerald-500/30 rounded-2xl p-5">
                  <h3 className="font-bold text-emerald-400">
                    Mock Test Result: {mockResult.obtainedMarks} / {mockResult.totalMarks} ({mockResult.status})
                  </h3>
                </div>
              )}

              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {mockTests.map((mt) => (
                  <div key={mt.id} className="bg-slate-900 border border-slate-800 rounded-xl p-4 flex justify-between items-center">
                    <div>
                      <h4 className="font-medium text-white">{mt.title}</h4>
                      <p className="text-xs text-slate-400">{mt.durationMinutes} min • {mt.totalMarks} Marks</p>
                    </div>
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => handleStartMockTest(mt)}
                        className="px-3 py-1.5 bg-indigo-600 rounded-lg text-xs font-medium"
                      >
                        Start Test
                      </button>
                      <button
                        type="button"
                        onClick={async () => {
                          if (!confirmDelete()) return;
                          await examPrepApi.deleteMockTest(mt.id);
                          setMockTests((prev) => prev.filter((item) => item.id !== mt.id));
                          toast.success('Deleted');
                        }}
                        className="p-1.5 rounded-lg text-slate-400 hover:text-red-400 hover:bg-red-500/10"
                        title="Delete"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* F. Flashcards */}
          {activeTab === 'flashcards' && (
            <div className="space-y-6">
              <form onSubmit={handleGenerateFlashcards}>
                <button
                  disabled={loading}
                  className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-500 rounded-xl text-sm font-semibold flex items-center gap-2 disabled:opacity-50"
                >
                  {loading && <Loader2 className="w-4 h-4 animate-spin" />}
                  Generate Flashcard Deck
                </button>
              </form>

              {activeDeck && activeDeck.cards?.length > 0 && (
                <div className="max-w-xl mx-auto space-y-4">
                  <div
                    onClick={() => setFlipped((f) => !f)}
                    className="cursor-pointer bg-slate-900 border border-indigo-500/40 rounded-2xl p-8 min-h-[200px] flex flex-col items-center justify-center text-center transition hover:border-indigo-400"
                  >
                    <span className="text-xs text-indigo-400 mb-2 flex items-center gap-1">
                      <RotateCw className="w-3 h-3" /> {flipped ? 'Answer (Click to flip)' : 'Question (Click to flip)'}
                    </span>
                    <p className="text-lg font-medium text-white">
                      {flipped ? activeDeck.cards[cardIndex].backText : activeDeck.cards[cardIndex].frontText}
                    </p>
                  </div>
                  <div className="flex justify-center gap-4">
                    <button
                      type="button"
                      onClick={async () => {
                        const currentCard = activeDeck.cards[cardIndex];
                        if (!currentCard) return;
                        try {
                          await examPrepApi.updateFlashcardProgress(currentCard.id, false);
                        } catch {
                          // ignore error silently
                        }
                        setFlipped(false);
                        setCardIndex((i) => (i + 1) % activeDeck.cards.length);
                      }}
                      className="px-4 py-2 rounded-xl bg-amber-600/20 border border-amber-500/40 text-amber-300 text-sm cursor-pointer"
                    >
                      Don't Know
                    </button>
                    <button
                      type="button"
                      onClick={async () => {
                        const currentCard = activeDeck.cards[cardIndex];
                        if (!currentCard) return;
                        try {
                          await examPrepApi.updateFlashcardProgress(currentCard.id, true);
                        } catch {
                          // ignore error silently
                        }
                        setFlipped(false);
                        setCardIndex((i) => (i + 1) % activeDeck.cards.length);
                      }}
                      className="px-4 py-2 rounded-xl bg-emerald-600/20 border border-emerald-500/40 text-emerald-300 text-sm cursor-pointer"
                    >
                      Know
                    </button>
                  </div>
                </div>
              )}

              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {decks.filter(Boolean).map((dk) => (
                  <div key={dk.id} className="bg-slate-900 border border-slate-800 rounded-xl p-4 flex justify-between items-center">
                    <div>
                      <h4 className="font-medium text-white">{dk?.title || 'Flashcard Deck'}</h4>
                      <p className="text-xs text-slate-400">{dk?.cards?.length || 0} cards</p>
                    </div>
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => { setActiveDeck(dk); setCardIndex(0); setFlipped(false); }}
                        className="px-3 py-1.5 bg-indigo-600 rounded-lg text-xs font-medium cursor-pointer"
                      >
                        Study
                      </button>
                      <button
                        type="button"
                        onClick={async () => {
                          if (!confirmDelete()) return;
                          await examPrepApi.deleteFlashcardDeck(dk.id);
                          setDecks((prev) => prev.filter((item) => item.id !== dk.id));
                          if (activeDeck?.id === dk.id) setActiveDeck(null);
                          toast.success('Deleted');
                        }}
                        className="p-1.5 rounded-lg text-slate-400 hover:text-red-400 hover:bg-red-500/10"
                        title="Delete"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* G. Answer Evaluator */}
          {activeTab === 'evaluator' && (
            <div className="space-y-6">
              <form onSubmit={handleEvaluateAnswer} className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-4">
                <input
                  value={evalQuestion}
                  onChange={(e) => setEvalQuestion(e.target.value)}
                  placeholder="Enter exam question..."
                  className="w-full bg-slate-800 border border-slate-700 rounded-xl px-3 py-2 text-sm text-white"
                />
                <textarea
                  rows={4}
                  value={evalAnswer}
                  onChange={(e) => setEvalAnswer(e.target.value)}
                  placeholder="Write your answer..."
                  className="w-full bg-slate-800 border border-slate-700 rounded-xl p-3 text-sm text-white"
                />
                <div className="flex items-center gap-4">
                  <input
                    type="number"
                    min={1}
                    max={100}
                    value={evalMaxMarks}
                    onChange={(e) => setEvalMaxMarks(Number(e.target.value))}
                    className="w-28 bg-slate-800 border border-slate-700 rounded-xl px-3 py-2 text-sm text-white"
                  />
                  <button
                    disabled={loading}
                    className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-500 rounded-xl text-sm font-semibold flex items-center gap-2 disabled:opacity-50"
                  >
                    {loading && <Loader2 className="w-4 h-4 animate-spin" />}
                    Evaluate Answer
                  </button>
                </div>
              </form>

              <div className="space-y-4">
                {evaluations.map((ev) => (
                  <div key={ev.id} className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-2">
                    <div className="flex justify-between items-center">
                      <span className="text-sm font-bold text-indigo-400">
                        AI-Based Estimated Marks: {ev.estimatedMarks} / {ev.maxMarks}
                      </span>
                      <div className="flex items-center gap-2">
                        <span className="text-xs text-slate-500">{ev.subject}</span>
                        <button
                          type="button"
                          onClick={async () => {
                            if (!confirmDelete()) return;
                            await examPrepApi.deleteEvaluation(ev.id);
                            setEvaluations((prev) => prev.filter((item) => item.id !== ev.id));
                            toast.success('Deleted');
                          }}
                          className="p-1.5 rounded-lg text-slate-400 hover:text-red-400 hover:bg-red-500/10"
                          title="Delete"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </div>
                    <p className="text-sm text-slate-300">{ev.feedback}</p>
                    {ev.improvements && <p className="text-xs text-amber-300">Improvements: {ev.improvements}</p>}
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* I. Study Planner */}
          {activeTab === 'planner' && (
            <div className="space-y-6">
              <form onSubmit={handleCreatePlan} className="bg-slate-900 border border-slate-800 rounded-2xl p-5 grid grid-cols-1 md:grid-cols-4 gap-4">
                <input
                  value={planTitle}
                  onChange={(e) => setPlanTitle(e.target.value)}
                  placeholder="Plan Title"
                  className="bg-slate-800 border border-slate-700 rounded-xl px-3 py-2 text-sm text-white"
                />
                <input
                  type="date"
                  value={examDate}
                  onChange={(e) => setExamDate(e.target.value)}
                  className="bg-slate-800 border border-slate-700 rounded-xl px-3 py-2 text-sm text-white"
                />
                <input
                  value={planTopic}
                  onChange={(e) => setPlanTopic(e.target.value)}
                  placeholder="First Topic to Study"
                  className="bg-slate-800 border border-slate-700 rounded-xl px-3 py-2 text-sm text-white"
                />
                <button
                  disabled={loading}
                  className="px-4 py-2 bg-indigo-600 hover:bg-indigo-500 rounded-xl text-sm font-semibold"
                >
                  Create Plan
                </button>
              </form>

              <div className="space-y-4">
                {plans.map((p) => (
                  <div key={p.id} className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-3">
                    <div className="flex justify-between items-center">
                      <h3 className="font-semibold text-white">{p.title} ({p.subject})</h3>
                      <div className="flex items-center gap-2">
                        <span className="text-xs text-slate-400">Exam: {p.examDate}</span>
                        <button
                          type="button"
                          onClick={async () => {
                            if (!confirmDelete()) return;
                            await examPrepApi.deleteStudyPlan(p.id);
                            setPlans((prev) => prev.filter((item) => item.id !== p.id));
                            toast.success('Deleted');
                          }}
                          className="p-1.5 rounded-lg text-slate-400 hover:text-red-400 hover:bg-red-500/10"
                          title="Delete"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </div>
                    <div className="space-y-2">
                      {(p.tasks || []).map((t: any) => (
                        <label key={t.id} className="flex items-center gap-3 text-sm text-slate-300 cursor-pointer">
                          <input
                            type="checkbox"
                            checked={t.completed}
                            onChange={async (e) => {
                              await examPrepApi.toggleStudyTask(t.id, e.target.checked);
                              loadTabData('planner');
                            }}
                          />
                          <span className={t.completed ? 'line-through text-slate-500' : ''}>
                            {t.chapter}: {t.topic}
                          </span>
                        </label>
                      ))}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* J. Weak Topics */}
          {activeTab === 'weaktopics' && (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
              <div className="bg-slate-900 border border-red-500/30 rounded-2xl p-5 space-y-3">
                <h3 className="font-semibold text-red-400">Weak Topics (&lt; 60% Accuracy)</h3>
                {(weakData.weakTopics || []).length === 0 ? (
                  <p className="text-sm text-slate-400">No weak topics detected yet. Attempt quizzes or mock tests!</p>
                ) : (
                  weakData.weakTopics.map((t: any) => (
                    <div key={t.id} className="flex justify-between text-sm bg-slate-800/60 p-3 rounded-xl">
                      <span>{t.subject} — {t.topic}</span>
                      <span className="text-red-400 font-semibold">{t.accuracyPercentage}%</span>
                    </div>
                  ))
                )}
              </div>
              <div className="bg-slate-900 border border-emerald-500/30 rounded-2xl p-5 space-y-3">
                <h3 className="font-semibold text-emerald-400">Strong Topics (&ge; 60% Accuracy)</h3>
                {(weakData.strongTopics || []).length === 0 ? (
                  <p className="text-sm text-slate-400">Complete quizzes to see your strong topics.</p>
                ) : (
                  weakData.strongTopics.map((t: any) => (
                    <div key={t.id} className="flex justify-between text-sm bg-slate-800/60 p-3 rounded-xl">
                      <span>{t.subject} — {t.topic}</span>
                      <span className="text-emerald-400 font-semibold">{t.accuracyPercentage}%</span>
                    </div>
                  ))
                )}
              </div>
            </div>
          )}

          {/* My Activity */}
          {activeTab === 'activity' && (
            <div className="space-y-6">
              <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                <div className="bg-slate-900 border border-slate-800 rounded-2xl p-4">
                  <p className="text-xs text-slate-400">Total Activities</p>
                  <p className="text-2xl font-bold text-white">{dashboardStats.totalActivities ?? 0}</p>
                </div>
                <div className="bg-slate-900 border border-slate-800 rounded-2xl p-4">
                  <p className="text-xs text-slate-400">Avg Quiz Score</p>
                  <p className="text-2xl font-bold text-indigo-400">{Math.round(dashboardStats.averageQuizScore ?? 0)}%</p>
                </div>
                <div className="bg-slate-900 border border-slate-800 rounded-2xl p-4">
                  <p className="text-xs text-slate-400">Mock Tests</p>
                  <p className="text-2xl font-bold text-emerald-400">{dashboardStats.mockTestsAttempted ?? 0}</p>
                </div>
                <div className="bg-slate-900 border border-slate-800 rounded-2xl p-4">
                  <p className="text-xs text-slate-400">Tasks Completed</p>
                  <p className="text-2xl font-bold text-amber-400">{dashboardStats.completedStudyTasks ?? 0}</p>
                </div>
              </div>
              <div className="bg-slate-900 border border-slate-800 rounded-2xl p-5 space-y-3">
                <h3 className="font-semibold text-white">Recent Activity</h3>
                {activities.filter(Boolean).length === 0 ? (
                  <p className="text-sm text-slate-400">No activities recorded yet. Start by generating exam prep, quizzes, or flashcards!</p>
                ) : (
                  activities.filter(Boolean).map((a) => (
                    <div key={a.id} className="flex justify-between items-center text-sm border-b border-slate-800 pb-2">
                      <div className="flex items-center gap-2">
                        <CheckCircle className="w-4 h-4 text-indigo-400 flex-shrink-0" />
                        <div>
                          <span className="text-white">{a.activityTitle}</span>
                          <div className="text-xs text-slate-400">
                            {a.subject ? `${a.subject} • ` : ''}{a.status}
                            {a.score != null ? ` • Score: ${a.score}%` : ''}
                          </div>
                        </div>
                      </div>
                      <div className="flex items-center gap-3">
                        <span className="text-xs text-slate-400">{new Date(a.createdAt).toLocaleString()}</span>
                        <button
                          type="button"
                          onClick={async () => {
                            if (!confirmDelete()) return;
                            try {
                              await examPrepApi.deleteActivity(a.id);
                              await loadTabData('activity');
                              toast.success('Deleted');
                            } catch {
                              toast.error('Failed to delete activity');
                            }
                          }}
                          className="p-1 rounded-lg text-slate-400 hover:text-red-400 hover:bg-red-500/10"
                          title="Delete"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </div>
                  ))
                )}
              </div>
            </div>
          )}
        </main>
      </div>
    </div>
  );
};

export default ExamPrepPage;
