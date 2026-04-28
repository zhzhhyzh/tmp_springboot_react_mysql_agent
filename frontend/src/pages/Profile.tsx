import { useEffect, useState } from 'react';
import { Card, Descriptions, Form, Input, Button, message, Table, Tag, Tabs } from 'antd';
import { userApi } from '../api/user';

export default function Profile() {
  const [me, setMe] = useState<any>(null);
  const [history, setHistory] = useState<any[]>([]);
  const [form] = Form.useForm();

  const load = async () => {
    const m = await userApi.me();
    setMe(m);
    form.setFieldsValue(m.profile || {});
    const h = await userApi.loginHistory(0, 20);
    setHistory(h.items || []);
  };

  useEffect(() => { load().catch(() => {}); }, []);

  const save = async (v: any) => {
    try {
      await userApi.updateProfile(v);
      message.success('saved');
      load();
    } catch (e: any) {
      message.error(e.message || 'save failed');
    }
  };

  if (!me) return null;

  return (
    <Tabs
      items={[
        {
          key: 'account',
          label: 'Account',
          children: (
            <Card>
              <Descriptions column={2} bordered size="small">
                <Descriptions.Item label="ID">{me.id}</Descriptions.Item>
                <Descriptions.Item label="Username">{me.username}</Descriptions.Item>
                <Descriptions.Item label="Email">{me.email}</Descriptions.Item>
                <Descriptions.Item label="Role">{me.role}</Descriptions.Item>
                <Descriptions.Item label="Status">{me.status}</Descriptions.Item>
                <Descriptions.Item label="Created">{me.createdAt}</Descriptions.Item>
              </Descriptions>
            </Card>
          ),
        },
        {
          key: 'profile',
          label: 'Profile',
          children: (
            <Card>
              <Form form={form} layout="vertical" onFinish={save} style={{ maxWidth: 520 }}>
                <Form.Item name="fullName" label="Full name"><Input /></Form.Item>
                <Form.Item name="phone" label="Phone"><Input /></Form.Item>
                <Form.Item name="avatar" label="Avatar URL"><Input /></Form.Item>
                <Form.Item name="bio" label="Bio"><Input.TextArea rows={3} /></Form.Item>
                <Button type="primary" htmlType="submit">Save</Button>
              </Form>
            </Card>
          ),
        },
        {
          key: 'history',
          label: 'Login history',
          children: (
            <Table
              rowKey="id"
              dataSource={history}
              columns={[
                { title: 'Time', dataIndex: 'loginTime' },
                { title: 'IP', dataIndex: 'ip' },
                { title: 'User-Agent', dataIndex: 'userAgent', ellipsis: true },
                {
                  title: 'Result', dataIndex: 'success',
                  render: (v: boolean) => v ? <Tag color="success">OK</Tag> : <Tag color="error">FAIL</Tag>,
                },
              ]}
            />
          ),
        },
      ]}
    />
  );
}
