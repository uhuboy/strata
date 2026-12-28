package com.voidfullstack.strata.data.local

import java.util.concurrent.TimeUnit

object DatabaseSeeder {
    suspend fun seedIfEmpty(dao: StrataDao) {
        if (dao.getProjectCount() > 0) return

        val now = System.currentTimeMillis()
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val hourMs = TimeUnit.HOURS.toMillis(1)

        // Labels
        val lblBug = dao.insertLabel(LabelEntity(name = "Bug", colorHex = "#E11D48"))
        val lblFeature = dao.insertLabel(LabelEntity(name = "Feature", colorHex = "#335CFF"))
        val lblDesign = dao.insertLabel(LabelEntity(name = "Design", colorHex = "#8B5CF6"))
        val lblPerf = dao.insertLabel(LabelEntity(name = "Performance", colorHex = "#D97706"))
        val lblOffline = dao.insertLabel(LabelEntity(name = "Offline", colorHex = "#059669"))
        val lblDocs = dao.insertLabel(LabelEntity(name = "Docs", colorHex = "#0284C7"))

        // Projects
        val projMobile = dao.insertProject(
            ProjectEntity(
                key = "STR",
                name = "Strata Mobile",
                description = "Core offline issue tracker, Kanban board, and smart notification flows.",
                colorHex = "#335CFF",
                iconName = "smartphone",
                nextIssueNumber = 9,
                createdAt = now - 14 * dayMs
            )
        )
        val projCore = dao.insertProject(
            ProjectEntity(
                key = "CORE",
                name = "Local Engine",
                description = "Room schema migrations, JSON backup portability, and query speed.",
                colorHex = "#059669",
                iconName = "storage",
                nextIssueNumber = 5,
                createdAt = now - 10 * dayMs
            )
        )
        val projOps = dao.insertProject(
            ProjectEntity(
                key = "OPS",
                name = "Release Ops",
                description = "Launch readiness, accessibility audit, and store metadata checklist.",
                colorHex = "#D97706",
                iconName = "rocket",
                nextIssueNumber = 4,
                createdAt = now - 6 * dayMs
            )
        )

        // Cycles
        val cycleQ1 = dao.insertCycle(
            CycleEntity(
                projectId = projMobile,
                name = "Cycle 1 · Foundation",
                description = "Complete offline board, issue editor, and reminder scheduling.",
                startDate = now - 4 * dayMs,
                endDate = now + 10 * dayMs,
                isCompleted = false
            )
        )
        val cycleQ2 = dao.insertCycle(
            CycleEntity(
                projectId = projMobile,
                name = "Cycle 2 · Polish & Export",
                description = "Batch actions, filter presets, and backup verification.",
                startDate = now + 11 * dayMs,
                endDate = now + 25 * dayMs,
                isCompleted = false
            )
        )
        val cycleCore = dao.insertCycle(
            CycleEntity(
                projectId = projCore,
                name = "Sprint A · Storage",
                description = "Finalize indexes and full JSON export/restore roundtrip.",
                startDate = now - 3 * dayMs,
                endDate = now + 7 * dayMs,
                isCompleted = false
            )
        )

        // Issues for Strata Mobile
        val issue1 = dao.insertIssue(
            IssueEntity(
                projectId = projMobile,
                sequenceNumber = 1,
                issueKey = "STR-1",
                title = "Build horizontal Kanban lanes with quick state transitions",
                description = "Support smooth horizontal browsing across Backlog, Todo, In Progress, Done, and Cancelled lanes with one-tap status moves.",
                state = IssueState.IN_PROGRESS,
                priority = IssuePriority.HIGH,
                cycleId = cycleQ1,
                dueDate = now + 2 * dayMs,
                reminderAt = now + 20 * hourMs,
                reminderEnabled = true,
                isStarred = true,
                createdAt = now - 4 * dayMs,
                updatedAt = now - 2 * hourMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(issue1, lblFeature))
        dao.insertIssueLabel(IssueLabelCrossRef(issue1, lblDesign))
        dao.insertSubTask(SubTaskEntity(issueId = issue1, title = "Design lane header with count pill", isCompleted = true, sortOrder = 0))
        dao.insertSubTask(SubTaskEntity(issueId = issue1, title = "Add quick-move state sheet", isCompleted = true, sortOrder = 1))
        dao.insertSubTask(SubTaskEntity(issueId = issue1, title = "Verify compact & tablet lane spacing", isCompleted = false, sortOrder = 2))
        dao.insertActivity(ActivityEntity(issueId = issue1, type = ActivityType.CREATED, message = "Created issue STR-1", createdAt = now - 4 * dayMs))
        dao.insertActivity(ActivityEntity(issueId = issue1, type = ActivityType.STATE_CHANGED, message = "Moved from Todo to In Progress", createdAt = now - 2 * hourMs))

        val issue2 = dao.insertIssue(
            IssueEntity(
                projectId = projMobile,
                sequenceNumber = 2,
                issueKey = "STR-2",
                title = "Schedule local push reminders with snooze & Mark Done",
                description = "Trigger AlarmManager reminders while offline and allow completing the issue straight from the notification shade.",
                state = IssueState.IN_PROGRESS,
                priority = IssuePriority.URGENT,
                cycleId = cycleQ1,
                dueDate = now + 1 * dayMs,
                reminderAt = now + 4 * hourMs,
                reminderEnabled = true,
                isStarred = true,
                createdAt = now - 3 * dayMs,
                updatedAt = now - 1 * hourMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(issue2, lblFeature))
        dao.insertIssueLabel(IssueLabelCrossRef(issue2, lblOffline))
        dao.insertSubTask(SubTaskEntity(issueId = issue2, title = "Configure notification channels", isCompleted = true, sortOrder = 0))
        dao.insertSubTask(SubTaskEntity(issueId = issue2, title = "Wire BootReceiver for reboot safety", isCompleted = true, sortOrder = 1))
        dao.insertActivity(ActivityEntity(issueId = issue2, type = ActivityType.CREATED, message = "Created issue STR-2", createdAt = now - 3 * dayMs))

        val issue3 = dao.insertIssue(
            IssueEntity(
                projectId = projMobile,
                sequenceNumber = 3,
                issueKey = "STR-3",
                title = "Fix filter chip overflow on narrow phones",
                description = "Ensure priority and state filter chips scroll horizontally with generous 48dp touch targets.",
                state = IssueState.TODO,
                priority = IssuePriority.HIGH,
                cycleId = cycleQ1,
                dueDate = now - 1 * dayMs,
                reminderEnabled = false,
                createdAt = now - 3 * dayMs,
                updatedAt = now - 8 * hourMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(issue3, lblBug))
        dao.insertIssueLabel(IssueLabelCrossRef(issue3, lblDesign))
        dao.insertActivity(ActivityEntity(issueId = issue3, type = ActivityType.CREATED, message = "Created issue STR-3", createdAt = now - 3 * dayMs))

        val issue4 = dao.insertIssue(
            IssueEntity(
                projectId = projMobile,
                sequenceNumber = 4,
                issueKey = "STR-4",
                title = "Add keyboard-safe quick create issue bottom sheet",
                description = "Keep Save action pinned above the soft keyboard when typing long descriptions.",
                state = IssueState.DONE,
                priority = IssuePriority.MEDIUM,
                cycleId = cycleQ1,
                dueDate = now - 2 * dayMs,
                createdAt = now - 6 * dayMs,
                updatedAt = now - 1 * dayMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(issue4, lblFeature))
        dao.insertActivity(ActivityEntity(issueId = issue4, type = ActivityType.STATE_CHANGED, message = "Completed and moved to Done", createdAt = now - 1 * dayMs))

        val issue5 = dao.insertIssue(
            IssueEntity(
                projectId = projMobile,
                sequenceNumber = 5,
                issueKey = "STR-5",
                title = "Design dark obsidian contrast tokens",
                description = "Tune surface elevation and semantic state colors for comfortable night reading.",
                state = IssueState.DONE,
                priority = IssuePriority.LOW,
                cycleId = cycleQ1,
                createdAt = now - 7 * dayMs,
                updatedAt = now - 2 * dayMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(issue5, lblDesign))

        val issue6 = dao.insertIssue(
            IssueEntity(
                projectId = projMobile,
                sequenceNumber = 6,
                issueKey = "STR-6",
                title = "Implement multi-label filtering & instant search",
                description = "Filter active issues by key, title, description, priority, and tags without lag.",
                state = IssueState.TODO,
                priority = IssuePriority.MEDIUM,
                cycleId = cycleQ1,
                dueDate = now + 4 * dayMs,
                createdAt = now - 2 * dayMs,
                updatedAt = now - 5 * hourMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(issue6, lblPerf))

        val issue7 = dao.insertIssue(
            IssueEntity(
                projectId = projMobile,
                sequenceNumber = 7,
                issueKey = "STR-7",
                title = "Add saved filter presets for triage view",
                description = "Remember frequently used combinations like 'Urgent + Unfinished' across restarts.",
                state = IssueState.BACKLOG,
                priority = IssuePriority.LOW,
                cycleId = cycleQ2,
                createdAt = now - 1 * dayMs,
                updatedAt = now - 1 * dayMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(issue7, lblFeature))

        val issue8 = dao.insertIssue(
            IssueEntity(
                projectId = projMobile,
                sequenceNumber = 8,
                issueKey = "STR-8",
                title = "Support markdown preview in issue notes",
                description = "Render bullet lists, inline code, and checklists cleanly offline.",
                state = IssueState.BACKLOG,
                priority = IssuePriority.NONE,
                cycleId = cycleQ2,
                createdAt = now - 1 * dayMs,
                updatedAt = now - 1 * dayMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(issue8, lblDocs))

        // Issues for Core Engine
        val core1 = dao.insertIssue(
            IssueEntity(
                projectId = projCore,
                sequenceNumber = 1,
                issueKey = "CORE-1",
                title = "Implement full JSON workspace export via SAF",
                description = "Export all projects, cycles, labels, issues, sub-tasks, and activity logs to a portable local JSON file.",
                state = IssueState.IN_PROGRESS,
                priority = IssuePriority.HIGH,
                cycleId = cycleCore,
                dueDate = now + 3 * dayMs,
                isStarred = true,
                createdAt = now - 4 * dayMs,
                updatedAt = now - 3 * hourMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(core1, lblOffline))
        dao.insertSubTask(SubTaskEntity(issueId = core1, title = "Serialize projects & cycles", isCompleted = true, sortOrder = 0))
        dao.insertSubTask(SubTaskEntity(issueId = core1, title = "Validate restore schema errors", isCompleted = false, sortOrder = 1))

        val core2 = dao.insertIssue(
            IssueEntity(
                projectId = projCore,
                sequenceNumber = 2,
                issueKey = "CORE-2",
                title = "Index foreign keys for instant board switching",
                description = "Avoid full table scans when jumping between projects and cycles.",
                state = IssueState.DONE,
                priority = IssuePriority.HIGH,
                cycleId = cycleCore,
                createdAt = now - 6 * dayMs,
                updatedAt = now - 2 * dayMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(core2, lblPerf))

        val core3 = dao.insertIssue(
            IssueEntity(
                projectId = projCore,
                sequenceNumber = 3,
                issueKey = "CORE-3",
                title = "Persist theme & digest preferences in DataStore",
                description = "Keep board mode, active project, and notification time locally saved.",
                state = IssueState.TODO,
                priority = IssuePriority.MEDIUM,
                cycleId = cycleCore,
                dueDate = now + 5 * dayMs,
                createdAt = now - 2 * dayMs,
                updatedAt = now - 2 * dayMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(core3, lblOffline))

        // Issues for Release Ops
        val ops1 = dao.insertIssue(
            IssueEntity(
                projectId = projOps,
                sequenceNumber = 1,
                issueKey = "OPS-1",
                title = "Audit TalkBack content descriptions on all icons",
                description = "Verify minimum 48dp touch targets and semantic labels across Board, Cycles, and Detail views.",
                state = IssueState.TODO,
                priority = IssuePriority.HIGH,
                dueDate = now + 2 * dayMs,
                createdAt = now - 2 * dayMs,
                updatedAt = now - 6 * hourMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(ops1, lblDesign))

        val ops2 = dao.insertIssue(
            IssueEntity(
                projectId = projOps,
                sequenceNumber = 2,
                issueKey = "OPS-2",
                title = "Write offline backup recovery quickstart guide",
                description = "Explain how users can restore JSON snapshots when switching phones.",
                state = IssueState.BACKLOG,
                priority = IssuePriority.LOW,
                createdAt = now - 3 * dayMs,
                updatedAt = now - 3 * dayMs
            )
        )
        dao.insertIssueLabel(IssueLabelCrossRef(ops2, lblDocs))

        // Starter Inbox Notifications
        dao.insertNotification(
            NotificationEntity(
                issueId = issue2,
                issueKey = "STR-2",
                title = "Urgent issue due tomorrow",
                body = "Schedule local push reminders with snooze & Mark Done is marked Urgent in Cycle 1.",
                type = NotificationType.REMINDER,
                isRead = false,
                createdAt = now - 45 * 60_000L
            )
        )
        dao.insertNotification(
            NotificationEntity(
                issueId = issue3,
                issueKey = "STR-3",
                title = "Overdue task needs attention",
                body = "Fix filter chip overflow on narrow phones passed its due date.",
                type = NotificationType.REMINDER,
                isRead = false,
                createdAt = now - 3 * hourMs
            )
        )
        dao.insertNotification(
            NotificationEntity(
                issueId = null,
                issueKey = null,
                title = "Offline Vault Ready",
                body = "All projects, issues, cycles, and reminders are stored strictly on your device.",
                type = NotificationType.STATUS_UPDATE,
                isRead = true,
                createdAt = now - 24 * hourMs
            )
        )
    }
}
