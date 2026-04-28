package com.example.app.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dedicated audit log channel for critical user actions.
 *
 * Each event is emitted to the "com.example.app.audit" logger which is wired
 * in logback-spring.xml to write to both logs/audit.log and the console. The
 * MDC already carries traceId/userId/clientIp so we only emit
 *   event | actor | target | critical keys -> value
 *
 * Example line (after logback pattern):
 *   2026-04-28 10:30:01.123 INFO  [http-nio] traceId=ab12cd34 uid=7 ip=1.2.3.4
 *   com.example.app.audit - action=TASK_CREATE actor=7 targetId=42
 *                           keys={title='Ship v1', status=TODO, assigneeId=3}
 *
 * NEVER pass passwords, raw JWTs, API keys, or full PII here. Pass only the
 * small set of "critical keys" that make the event auditable.
 */
public final class AuditLog {

    private static final Logger AUDIT = LoggerFactory.getLogger("com.example.app.audit");

    private AuditLog() {}

    /** Log a successful action. */
    public static void event(String action, Long actorId, Object targetId, String criticalKeys) {
        AUDIT.info("action={} actor={} targetId={} keys={}",
                action, actorId, targetId, criticalKeys);
    }

    /** Log an action without a target entity (e.g. login, logout). */
    public static void event(String action, Long actorId, String criticalKeys) {
        AUDIT.info("action={} actor={} keys={}", action, actorId, criticalKeys);
    }

    /** Log a failed action (for security / error trace). */
    public static void failure(String action, Long actorId, String reason, String criticalKeys) {
        AUDIT.warn("action={} actor={} FAILED reason='{}' keys={}",
                action, actorId, reason, criticalKeys);
    }

    /** Common action constants so call sites stay consistent. */
    public static final class Actions {
        public static final String USER_REGISTER = "USER_REGISTER";
        public static final String USER_LOGIN = "USER_LOGIN";
        public static final String USER_LOGIN_FAIL = "USER_LOGIN_FAIL";
        public static final String USER_LOGOUT = "USER_LOGOUT";
        public static final String USER_REFRESH = "TOKEN_REFRESH";
        public static final String PROFILE_UPDATE = "PROFILE_UPDATE";
        public static final String TASK_CREATE = "TASK_CREATE";
        public static final String TASK_UPDATE = "TASK_UPDATE";
        public static final String TASK_DELETE = "TASK_DELETE";
        public static final String AGENT_CHAT = "AGENT_CHAT";
        private Actions() {}
    }
}
