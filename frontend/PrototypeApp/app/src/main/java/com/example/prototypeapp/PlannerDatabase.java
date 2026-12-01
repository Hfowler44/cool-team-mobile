package com.example.prototypeapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class PlannerDatabase extends SQLiteOpenHelper {
    static final ExecutorService worker = Executors.newSingleThreadExecutor();
    private static PlannerDatabase instance;

    public static synchronized PlannerDatabase get(Context context) {
        if (instance == null) instance = new PlannerDatabase(context.getApplicationContext());
        return instance;
    }

    private PlannerDatabase(Context context) {
        super(context, "planner.db", null, 2);
    }

    @Override public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE courses (id INTEGER PRIMARY KEY, name TEXT COLLATE NOCASE NOT NULL UNIQUE CHECK(length(trim(name)) > 0), priority INTEGER NOT NULL CHECK(priority BETWEEN 0 AND 2))");
        db.execSQL("CREATE TABLE tasks (id INTEGER PRIMARY KEY, course_id INTEGER NOT NULL REFERENCES courses(id), title TEXT NOT NULL CHECK(length(trim(title)) > 0), due_date TEXT NOT NULL, difficulty INTEGER NOT NULL CHECK(difficulty BETWEEN 0 AND 2), priority INTEGER NOT NULL CHECK(priority BETWEEN 0 AND 2), notes TEXT NOT NULL DEFAULT '')");
        addPlanningTables(db);
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion == 1 && newVersion == 2) {
            addPlanningTables(db);
            return;
        }
        throw new IllegalStateException("Missing database migration from " + oldVersion + " to " + newVersion);
    }

    private static void addPlanningTables(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE tasks ADD COLUMN type TEXT NOT NULL DEFAULT 'GENERAL' CHECK(type IN ('GENERAL','ASSIGNMENT','QUIZ','EXAM','STUDY_SESSION'))");
        db.execSQL("CREATE INDEX tasks_by_due ON tasks(due_date, priority)");
        db.execSQL("CREATE INDEX tasks_by_course ON tasks(course_id)");
        db.execSQL("CREATE TABLE reminders (id INTEGER PRIMARY KEY, task_id INTEGER NOT NULL REFERENCES tasks(id) ON DELETE CASCADE, at_ms INTEGER NOT NULL, UNIQUE(task_id, at_ms))");
        db.execSQL("CREATE INDEX reminders_by_time ON reminders(at_ms)");
        db.execSQL("CREATE TABLE study_blocks (id INTEGER PRIMARY KEY, task_id INTEGER NOT NULL REFERENCES tasks(id) ON DELETE CASCADE, start_ms INTEGER NOT NULL, end_ms INTEGER NOT NULL CHECK(end_ms > start_ms))");
        db.execSQL("CREATE INDEX blocks_by_start ON study_blocks(start_ms)");
        db.execSQL("CREATE INDEX blocks_by_task ON study_blocks(task_id)");
    }

    static final class Course {
        final long id;
        final String name;
        final int priority;

        Course(long id, String name, int priority) {
            this.id = id;
            this.name = name;
            this.priority = priority;
        }

        @Override public String toString() { return name; }
    }

    void saveCourse(long id, String name, int priority) {
        ContentValues values = new ContentValues();
        values.put("name", name.trim());
        values.put("priority", priority);
        if (id == 0) getWritableDatabase().insertOrThrow("courses", null, values);
        else getWritableDatabase().update("courses", values, "id=?", new String[]{Long.toString(id)});
    }

    List<Course> courses() {
        List<Course> courses = new ArrayList<>();
        try (Cursor rows = getReadableDatabase().rawQuery("SELECT id, name, priority FROM courses ORDER BY priority DESC, name", null)) {
            while (rows.moveToNext()) courses.add(new Course(rows.getLong(0), rows.getString(1), rows.getInt(2)));
        }
        return courses;
    }

    long addTask(long courseId, String title, LocalDate due, int difficulty, int priority) {
        return addTask(courseId, title, due, difficulty, priority, TaskType.GENERAL, "");
    }

    enum TaskType { GENERAL, ASSIGNMENT, QUIZ, EXAM, STUDY_SESSION }

    long addTask(long courseId, String title, LocalDate due, int difficulty, int priority,
                 TaskType type, String notes) {
        return getWritableDatabase().insertOrThrow("tasks", null,
                taskValues(courseId, title, due, difficulty, priority, type, notes));
    }

    boolean updateTask(long id, long courseId, String title, LocalDate due, int difficulty,
                       int priority, TaskType type, String notes) {
        return getWritableDatabase().update("tasks",
                taskValues(courseId, title, due, difficulty, priority, type, notes),
                "id=?", idArg(id)) == 1;
    }

    boolean deleteTask(long id) {
        return getWritableDatabase().delete("tasks", "id=?", idArg(id)) == 1;
    }

    private static String[] idArg(long id) {
        return new String[]{Long.toString(id)};
    }

    private static ContentValues taskValues(long courseId, String title, LocalDate due,
                                            int difficulty, int priority, TaskType type, String notes) {
        ContentValues values = new ContentValues();
        values.put("course_id", courseId);
        values.put("title", title.trim());
        values.put("due_date", due.toString());
        values.put("difficulty", difficulty);
        values.put("priority", priority);
        values.put("type", Objects.requireNonNull(type).name());
        values.put("notes", Objects.requireNonNull(notes));
        return values;
    }

    List<Task> upcomingTasks(LocalDate from) {
        List<Task> tasks = new ArrayList<>();
        String query = "SELECT t.id, t.title, t.priority, t.due_date FROM tasks t JOIN courses c ON c.id=t.course_id WHERE t.due_date >= ?" + DUE_ORDER;
        try (Cursor rows = getReadableDatabase().rawQuery(query, new String[]{from.toString()})) {
            while (rows.moveToNext()) tasks.add(new Task(rows.getString(0), rows.getString(1), rows.getInt(2) * 50, rows.getString(3)));
        }
        return tasks;
    }

    static final class TaskDetails {
        final long id;
        final long courseId;
        final String courseName;
        final String title;
        final LocalDate dueDate;
        final int difficulty;
        final int priority;
        final TaskType type;
        final String notes;

        private TaskDetails(Cursor row) {
            id = row.getLong(0);
            courseId = row.getLong(1);
            courseName = row.getString(2);
            title = row.getString(3);
            dueDate = LocalDate.parse(row.getString(4));
            difficulty = row.getInt(5);
            priority = row.getInt(6);
            type = TaskType.valueOf(row.getString(7));
            notes = row.getString(8);
        }
    }

    private static final String DETAILS_QUERY =
            "SELECT t.id, t.course_id, c.name, t.title, t.due_date, t.difficulty, t.priority, t.type, t.notes " +
                    "FROM tasks t JOIN courses c ON c.id=t.course_id ";
    private static final String DUE_ORDER = " ORDER BY t.due_date, t.priority DESC, c.priority DESC, t.id";

    TaskDetails getTask(long id) {
        try (Cursor rows = getReadableDatabase().rawQuery(DETAILS_QUERY + "WHERE t.id=?", idArg(id))) {
            return rows.moveToFirst() ? new TaskDetails(rows) : null;
        }
    }

    List<TaskDetails> tasksDueBetween(LocalDate firstDay, LocalDate lastDay) {
        if (lastDay.isBefore(firstDay)) throw new IllegalArgumentException("Invalid date range");
        String[] args = {firstDay.toString(), lastDay.toString()};
        String sql = DETAILS_QUERY + "WHERE t.due_date BETWEEN ? AND ?" + DUE_ORDER;
        List<TaskDetails> tasks = new ArrayList<>();
        try (Cursor rows = getReadableDatabase().rawQuery(sql, args)) {
            while (rows.moveToNext()) tasks.add(new TaskDetails(rows));
        }
        return tasks;
    }

    static final class Reminder {
        final long id;
        final long taskId;
        final Instant at;

        private Reminder(Cursor row) {
            id = row.getLong(0);
            taskId = row.getLong(1);
            at = Instant.ofEpochMilli(row.getLong(2));
        }
    }

    long addReminder(long taskId, Instant at) {
        ContentValues values = new ContentValues();
        values.put("task_id", taskId);
        values.put("at_ms", at.toEpochMilli());
        return getWritableDatabase().insertOrThrow("reminders", null, values);
    }

    List<Reminder> remindersForTask(long taskId) {
        return readReminders("WHERE task_id=?", idArg(taskId));
    }

    List<Reminder> remindersFrom(Instant from) {
        return readReminders("WHERE at_ms>=?", idArg(from.toEpochMilli()));
    }

    private List<Reminder> readReminders(String filter, String[] args) {
        String sql = "SELECT id, task_id, at_ms FROM reminders " + filter + " ORDER BY at_ms, id";
        List<Reminder> reminders = new ArrayList<>();
        try (Cursor rows = getReadableDatabase().rawQuery(sql, args)) {
            while (rows.moveToNext()) reminders.add(new Reminder(rows));
        }
        return reminders;
    }

    boolean removeReminder(long id) {
        return getWritableDatabase().delete("reminders", "id=?", idArg(id)) == 1;
    }

    static final class StudyBlock {
        final long id;
        final long taskId;
        final String title;
        final Instant start;
        final Instant end;

        private StudyBlock(Cursor row) {
            id = row.getLong(0);
            taskId = row.getLong(1);
            title = row.getString(2);
            start = Instant.ofEpochMilli(row.getLong(3));
            end = Instant.ofEpochMilli(row.getLong(4));
        }
    }

    long addStudyBlock(long taskId, Instant start, Instant end) {
        ContentValues values = new ContentValues();
        values.put("task_id", taskId);
        values.put("start_ms", start.toEpochMilli());
        values.put("end_ms", end.toEpochMilli());
        return getWritableDatabase().insertOrThrow("study_blocks", null, values);
    }

    List<StudyBlock> blocksBetween(Instant startInclusive, Instant endExclusive) {
        if (!endExclusive.isAfter(startInclusive)) throw new IllegalArgumentException("Invalid time range");
        String sql = "SELECT b.id, t.id, t.title, b.start_ms, b.end_ms FROM study_blocks b " +
                "JOIN tasks t ON t.id=b.task_id JOIN courses c ON c.id=t.course_id " +
                "WHERE b.start_ms < ? AND b.end_ms > ? " +
                "ORDER BY b.start_ms, t.priority DESC, c.priority DESC, b.id";
        String[] args = {Long.toString(endExclusive.toEpochMilli()), Long.toString(startInclusive.toEpochMilli())};
        List<StudyBlock> blocks = new ArrayList<>();
        try (Cursor rows = getReadableDatabase().rawQuery(sql, args)) {
            while (rows.moveToNext()) blocks.add(new StudyBlock(rows));
        }
        return blocks;
    }

    boolean removeStudyBlock(long id) {
        return getWritableDatabase().delete("study_blocks", "id=?", idArg(id)) == 1;
    }
}