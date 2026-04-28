import { api } from './client';

export interface Task {
  id: number;
  title: string;
  description?: string;
  status: 'TODO' | 'DOING' | 'DONE';
  assigneeId?: number;
  dueDate?: string;
  createdAt: string;
  updatedAt: string;
}

export interface TaskQuery {
  keyword?: string;
  status?: 'TODO' | 'DOING' | 'DONE';
  page?: number;
  size?: number;
}

export interface Page<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
}

export const tasksApi = {
  list: (q: TaskQuery = {}) =>
    api.get<Page<Task>>('/tasks', { params: q }).then((r) => r.data as unknown as Page<Task>),
  get: (id: number) => api.get<Task>(`/tasks/${id}`).then((r) => r.data as unknown as Task),
  create: (body: Partial<Task>) =>
    api.post<Task>('/tasks', body).then((r) => r.data as unknown as Task),
  update: (id: number, body: Partial<Task>) =>
    api.put<Task>(`/tasks/${id}`, body).then((r) => r.data as unknown as Task),
  remove: (id: number) => api.delete(`/tasks/${id}`).then(() => undefined),
};
