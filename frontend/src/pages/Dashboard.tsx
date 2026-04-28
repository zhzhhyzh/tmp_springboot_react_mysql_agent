import { Card, Col, Row, Statistic, Typography } from 'antd';
import { useAuthStore } from '../store/authStore';

export default function Dashboard() {
  const user = useAuthStore((s) => s.user);
  return (
    <div>
      <Typography.Title level={3}>Welcome, {user?.username}</Typography.Title>
      <Typography.Paragraph type="secondary">
        This is a fast-start template: Spring Boot + MySQL + Redis + React + Agent Orchestrator.
      </Typography.Paragraph>
      <Row gutter={16} style={{ marginTop: 16 }}>
        <Col span={8}>
          <Card>
            <Statistic title="Role" value={user?.role ?? '-'} />
          </Card>
        </Col>
        <Col span={8}>
          <Card>
            <Statistic title="Email" value={user?.email ?? '-'} />
          </Card>
        </Col>
        <Col span={8}>
          <Card>
            <Statistic title="User ID" value={user?.id ?? '-'} />
          </Card>
        </Col>
      </Row>
    </div>
  );
}
