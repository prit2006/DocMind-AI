import { api } from './api';

export const examPrepApi = {
  // Dashboard & Activities
  getDashboard: async () => (await api.get('/exam-prep/dashboard')).data,
  getActivities: async (page = 0, size = 20) => (await api.get(`/exam-prep/activities?page=${page}&size=${size}`)).data,

  // A. AI Exam Prep Sessions
  generateSession: async (payload: { documentId?: string; subject: string; chapter?: string; difficulty: string }) =>
    (await api.post('/exam-prep/sessions', payload)).data,
  getSessions: async (page = 0, size = 10) => (await api.get(`/exam-prep/sessions?page=${page}&size=${size}`)).data,

  // B. Important Questions
  generateImportantQuestions: async (payload: {
    documentId?: string;
    subject: string;
    chapter?: string;
    marks: number;
    questionType: string;
    difficulty: string;
    count: number;
  }) => (await api.post('/exam-prep/important-questions', payload)).data,
  getImportantQuestions: async (page = 0, size = 20) =>
    (await api.get(`/exam-prep/important-questions?page=${page}&size=${size}`)).data,
  toggleSaveQuestion: async (id: number, saved: boolean) =>
    (await api.patch(`/exam-prep/important-questions/${id}/save?saved=${saved}`)).data,

  // C & H. Revision Notes & Last-Minute Revision
  generateRevisionNote: async (payload: {
    documentId?: string;
    subject: string;
    chapter?: string;
    topic?: string;
    noteType: 'QUICK_REVISION' | 'LAST_MINUTE';
  }) => (await api.post('/exam-prep/revision-notes', payload)).data,
  getRevisionNotes: async (page = 0, size = 20) =>
    (await api.get(`/exam-prep/revision-notes?page=${page}&size=${size}`)).data,

  // D. Quizzes
  generateQuiz: async (payload: {
    documentId?: string;
    subject: string;
    topic?: string;
    difficulty: string;
    numQuestions: number;
  }) => (await api.post('/exam-prep/quizzes', payload)).data,
  getQuizzes: async (page = 0, size = 10) => (await api.get(`/exam-prep/quizzes?page=${page}&size=${size}`)).data,
  submitQuizAttempt: async (quizId: number, selectedAnswers: Record<number, number>, timeSpentSeconds: number) =>
    (await api.post(`/exam-prep/quizzes/${quizId}/attempts`, { selectedAnswers, timeSpentSeconds })).data,
  getQuizAttempts: async () => (await api.get('/exam-prep/quizzes/attempts')).data,

  // E. Mock Tests
  generateMockTest: async (payload: {
    documentId?: string;
    subject: string;
    durationMinutes: number;
    totalMarks: number;
    mcqCount: number;
    descriptiveCount: number;
  }) => (await api.post('/exam-prep/mock-tests', payload)).data,
  getMockTests: async (page = 0, size = 10) => (await api.get(`/exam-prep/mock-tests?page=${page}&size=${size}`)).data,
  startMockTest: async (mockTestId: number) => (await api.post(`/exam-prep/mock-tests/${mockTestId}/start`)).data,
  submitMockTest: async (
    attemptId: number,
    answers: Array<{ questionIndex: number; selectedOptionIndex?: number; descriptiveAnswer?: string; markedForReview: boolean }>,
    timeSpentSeconds: number,
    timedOut: boolean
  ) => (await api.post(`/exam-prep/mock-tests/attempts/${attemptId}/submit`, { answers, timeSpentSeconds, timedOut })).data,
  getMockTestAttempts: async () => (await api.get('/exam-prep/mock-tests/attempts')).data,

  // F. Flashcards
  generateFlashcards: async (payload: { documentId?: string; subject: string; topic?: string; count: number }) =>
    (await api.post('/exam-prep/flashcards', payload)).data,
  getFlashcardDecks: async (page = 0, size = 10) => (await api.get(`/exam-prep/flashcards?page=${page}&size=${size}`)).data,
  updateFlashcardProgress: async (cardId: number, known: boolean) =>
    (await api.patch(`/exam-prep/flashcards/cards/${cardId}?known=${known}`)).data,

  // G. Answer Evaluator
  evaluateAnswer: async (payload: {
    documentId?: string;
    subject: string;
    questionText: string;
    studentAnswer: string;
    maxMarks: number;
  }) => (await api.post('/exam-prep/evaluations', payload)).data,
  getEvaluations: async (page = 0, size = 10) => (await api.get(`/exam-prep/evaluations?page=${page}&size=${size}`)).data,

  // I. Study Planner
  createStudyPlan: async (payload: {
    title: string;
    subject: string;
    examDate: string;
    dailyTargetHours: number;
    tasks: Array<{ chapter: string; topic: string; targetDate?: string }>;
  }) => (await api.post('/exam-prep/study-plans', payload)).data,
  getStudyPlans: async () => (await api.get('/exam-prep/study-plans')).data,
  toggleStudyTask: async (taskId: number, completed: boolean) =>
    (await api.patch(`/exam-prep/study-plans/tasks/${taskId}?completed=${completed}`)).data,

  // J. Weak Topics
  getWeakTopics: async () => (await api.get('/exam-prep/weak-topics')).data,

  // Delete endpoints
  deleteSession: async (id: number) => (await api.delete(`/exam-prep/sessions/${id}`)).data,
  deleteImportantQuestion: async (id: number) => (await api.delete(`/exam-prep/important-questions/${id}`)).data,
  deleteRevisionNote: async (id: number) => (await api.delete(`/exam-prep/revision-notes/${id}`)).data,
  deleteQuiz: async (id: number) => (await api.delete(`/exam-prep/quizzes/${id}`)).data,
  deleteMockTest: async (id: number) => (await api.delete(`/exam-prep/mock-tests/${id}`)).data,
  deleteFlashcardDeck: async (id: number) => (await api.delete(`/exam-prep/flashcards/${id}`)).data,
  deleteEvaluation: async (id: number) => (await api.delete(`/exam-prep/evaluations/${id}`)).data,
  deleteStudyPlan: async (id: number) => (await api.delete(`/exam-prep/study-plans/${id}`)).data,
  deleteActivity: async (id: number) => (await api.delete(`/exam-prep/activities/${id}`)).data,
};

export const adminExamApi = {
  getOverview: async () => (await api.get('/admin/exam-analytics/overview')).data,
  getStudents: async (search = '') =>
    (await api.get(`/admin/exam-analytics/students${search ? `?search=${encodeURIComponent(search)}` : ''}`)).data,
  getStudentDetails: async (userId: number) => (await api.get(`/admin/exam-analytics/students/${userId}`)).data,
  getActivities: async (page = 0, size = 25) =>
    (await api.get(`/admin/exam-analytics/activities?page=${page}&size=${size}`)).data,
  getPerformance: async (days = 30) => (await api.get(`/admin/exam-analytics/performance?days=${days}`)).data,
  getSubjects: async () => (await api.get('/admin/exam-analytics/subjects')).data,
  getTopics: async () => (await api.get('/admin/exam-analytics/topics')).data,
};
