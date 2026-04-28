import { api } from './client';

export interface ChatMessage {
  role: 'user' | 'assistant' | 'system';
  content: string;
}

export const agentApi = {
  chat: (messages: ChatMessage[]) =>
    api.post('/agent/chat', { messages }).then((r) => r.data as any),
  health: () => api.get('/agent/health').then((r) => r.data as any),
};
