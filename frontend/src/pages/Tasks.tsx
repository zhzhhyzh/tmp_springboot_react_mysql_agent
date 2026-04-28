import { useEffect, useState } from 'react';
import {
  Button, Input, Modal, Form, Select, DatePicker, Space, Table, Tag, message, Popconfirm,
} from 'antd';
import dayjs from 'dayjs';
import { tasksApi, Task } from '../api/tasks';

const statusColors: Record<string, string> = { TODO: 'default', DOING: 'processing', DONE: 'success' };

export default function Tasks() {
  const [data, setData] = useState<Task[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [keyword, setKeyword] = useState('');
  const [status, setStatus] = useState<string | undefined>();
  const [loading, setLoading] = useState(false);

  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<Task | null>(null);
  const [form] = Form.useForm();

  const load = async () => {
    setLoading(true);
    try {
      const res = await tasksApi.list({ keyword, status: status as any, page, size });
      setData(res.items);
      setTotal(res.total);
    } catch (e: any) {
      message.error(e.message || 'load failed');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [page, size]);

  const openCreate = () => {
    setEditing(null);
    form.resetFields();
    setOpen(true);
  };

  const openEdit = (row: Task) => {
    setEditing(row);
    form.setFieldsValue({
      ...row,
      dueDate: row.dueDate ? dayjs(row.dueDate) : null,
    });
    setOpen(true);
  };

  const submit = async () => {
    const v = await form.validateFields();
    const payload = {
      ...v,
      dueDate: v.dueDate ? dayjs(v.dueDate).format('YYYY-MM-DD') : null,
    };
    try {
      if (editing) {
        await tasksApi.update(editing.id, payload);
        message.success('updated');
      } else {
        await tasksApi.create(payload);
        message.success('created');
      }
      setOpen(false);
      load();
    } catch (e: any) {
      message.error(e.message || 'save failed');
    }
  };

  const remove = async (id: number) => {
    try {
      await tasksApi.remove(id);
      message.success('deleted');
      load();
    } catch (e: any) {
      message.error(e.message || 'delete failed');
    }
  };

  const columns = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    { title: 'Title', dataIndex: 'title' },
    {
      title: 'Status', dataIndex: 'status', width: 120,
      render: (v: string) => <Tag color={statusColors[v]}>{v}</Tag>,
    },
    { title: 'Due Date', dataIndex: 'dueDate', width: 140 },
    { title: 'Updated', dataIndex: 'updatedAt', width: 180 },
    {
      title: 'Actions', width: 180,
      render: (_: any, row: Task) => (
        <Space>
          <Button size="small" onClick={() => openEdit(row)}>Edit</Button>
          <Popconfirm title="Delete this task?" onConfirm={() => remove(row.id)}>
            <Button size="small" danger>Delete</Button>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  return (
    <div>
      <Space style={{ marginBottom: 12 }} wrap>
        <Input.Search
          placeholder="search by title or description"
          allowClear
          style={{ width: 280 }}
          onSearch={(v) => { setKeyword(v); setPage(0); load(); }}
        />
        <Select
          placeholder="status"
          allowClear
          style={{ width: 140 }}
          options={[{ value: 'TODO' }, { value: 'DOING' }, { value: 'DONE' }]}
          onChange={(v) => { setStatus(v); setPage(0); load(); }}
        />
        <Button type="primary" onClick={openCreate}>New Task</Button>
      </Space>
      <Table
        rowKey="id"
        loading={loading}
        columns={columns as any}
        dataSource={data}
        pagination={{
          current: page + 1,
          pageSize: size,
          total,
          onChange: (p, s) => { setPage(p - 1); setSize(s); },
        }}
      />

      <Modal
        title={editing ? 'Edit Task' : 'Create Task'}
        open={open}
        onCancel={() => setOpen(false)}
        onOk={submit}
        destroyOnClose
      >
        <Form form={form} layout="vertical" initialValues={{ status: 'TODO' }}>
          <Form.Item name="title" label="Title" rules={[{ required: true, max: 200 }]}>
            <Input />
          </Form.Item>
          <Form.Item name="description" label="Description">
            <Input.TextArea rows={4} />
          </Form.Item>
          <Form.Item name="status" label="Status">
            <Select options={[{ value: 'TODO' }, { value: 'DOING' }, { value: 'DONE' }]} />
          </Form.Item>
          <Form.Item name="dueDate" label="Due Date">
            <DatePicker style={{ width: '100%' }} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
