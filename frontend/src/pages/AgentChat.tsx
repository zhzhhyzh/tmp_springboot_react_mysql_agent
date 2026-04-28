import { useState } from 'react';
import { Button, Card, Input, List, Spin, Typography, message } from 'antd';
import { agentApi, ChatMessage } from '../api/agent';

export default function AgentChat() {
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);

  const send = async () => {
    const text = input.trim();
    if (!text) return;
    const next: ChatMessage[] = [...messages, { role: 'user', content: text }];
    setMessages(next);
    setInput('');
    setLoading(true);
    try {
      const res = await agentApi.chat(next);
      const reply: string = res?.reply ?? '(empty response)';
      setMessages([...next, { role: 'assistant', content: reply }]);
    } catch (e: any) {
      message.error(e.message || 'request failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Card title="Agent Chat" extra={<Typography.Text type="secondary">Powered by orchestrator service</Typography.Text>}>
      <List
        style={{ maxHeight: 420, overflowY: 'auto', marginBottom: 12 }}
        dataSource={messages}
        locale={{ emptyText: 'Say hi to the agent...' }}
        renderItem={(m) => (
          <List.Item style={{ display: 'block' }}>
            <b>{m.role === 'user' ? 'You' : 'Agent'}:</b>
            <div style={{ whiteSpace: 'pre-wrap', marginTop: 4 }}>{m.content}</div>
          </List.Item>
        )}
      />
      <Input.TextArea
        rows={3}
        value={input}
        onChange={(e) => setInput(e.target.value)}
        onPressEnter={(e) => {
          if (!e.shiftKey) { e.preventDefault(); send(); }
        }}
        placeholder="Type a message (Enter to send, Shift+Enter for newline)"
      />
      <div style={{ marginTop: 8, textAlign: 'right' }}>
        {loading && <Spin style={{ marginRight: 12 }} />}
        <Button type="primary" onClick={send} disabled={loading}>Send</Button>
      </div>
    </Card>
  );
}
