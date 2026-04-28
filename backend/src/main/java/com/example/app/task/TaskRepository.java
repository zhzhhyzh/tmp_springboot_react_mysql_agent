package com.example.app.task;

import com.example.app.task.entity.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, Long> {

    @Query("""
        select t from Task t
        where (:keyword is null or :keyword = ''
               or lower(t.title) like lower(concat('%', :keyword, '%'))
               or lower(t.description) like lower(concat('%', :keyword, '%')))
          and (:status is null or t.status = :status)
        """)
    Page<Task> search(@Param("keyword") String keyword,
                      @Param("status") TaskStatus status,
                      Pageable pageable);
}
