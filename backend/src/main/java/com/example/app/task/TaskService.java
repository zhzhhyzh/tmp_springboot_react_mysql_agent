package com.example.app.task;

import com.example.app.common.AuditLog;
import com.example.app.common.AuditLog.Actions;
import com.example.app.common.BusinessException;
import com.example.app.common.PageResult;
import com.example.app.security.JwtAuthenticationFilter.AuthUser;
import com.example.app.task.dto.TaskReq;
import com.example.app.task.entity.Task;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository repo;

    @Transactional(readOnly = true)
    public PageResult<Task> list(String keyword, TaskStatus status, int page, int size) {
        var pg = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"));
        var result = PageResult.from(repo.search(keyword, status, pg));
        log.debug("task list actor={} keyword='{}' status={} page={} size={} total={}",
                currentActor(), keyword, status, page, size, result.getTotal());
        return result;
    }

    @Transactional(readOnly = true)
    public Task get(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new BusinessException(404, "task not found"));
    }

    @Transactional
    @CacheEvict(value = "tasks", allEntries = true)
    public Task create(TaskReq req) {
        Task t = new Task();
        apply(t, req, true);
        Task saved = repo.save(t);
        AuditLog.event(Actions.TASK_CREATE, currentActor(), saved.getId(),
                String.format("{title='%s', status=%s, assigneeId=%s, dueDate=%s}",
                        saved.getTitle(), saved.getStatus(),
                        saved.getAssigneeId(), saved.getDueDate()));
        return saved;
    }

    @Transactional
    @CacheEvict(value = "tasks", allEntries = true)
    public Task update(Long id, TaskReq req) {
        Task t = get(id);
        // capture before-state for audit trail
        String before = String.format("{title='%s', status=%s, assigneeId=%s, dueDate=%s}",
                t.getTitle(), t.getStatus(), t.getAssigneeId(), t.getDueDate());
        apply(t, req, false);
        Task saved = repo.save(t);
        String after = String.format("{title='%s', status=%s, assigneeId=%s, dueDate=%s}",
                saved.getTitle(), saved.getStatus(), saved.getAssigneeId(), saved.getDueDate());
        AuditLog.event(Actions.TASK_UPDATE, currentActor(), id,
                "before=" + before + ", after=" + after);
        return saved;
    }

    @Transactional
    @CacheEvict(value = "tasks", allEntries = true)
    public void delete(Long id) {
        Task t = repo.findById(id)
                .orElseThrow(() -> {
                    AuditLog.failure(Actions.TASK_DELETE, currentActor(), "not found", "id=" + id);
                    return new BusinessException(404, "task not found");
                });
        repo.deleteById(id);
        AuditLog.event(Actions.TASK_DELETE, currentActor(), id,
                String.format("{title='%s', status=%s}", t.getTitle(), t.getStatus()));
    }

    private void apply(Task t, TaskReq req, boolean isNew) {
        t.setTitle(req.getTitle());
        t.setDescription(req.getDescription());
        if (req.getStatus() != null) {
            t.setStatus(req.getStatus());
        } else if (isNew) {
            t.setStatus(TaskStatus.TODO);
        }
        t.setAssigneeId(req.getAssigneeId());
        t.setDueDate(req.getDueDate());
    }

    /** Pull the authenticated user id from SecurityContext for audit tagging. */
    private Long currentActor() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthUser u) {
            return u.userId();
        }
        return null;
    }
}
