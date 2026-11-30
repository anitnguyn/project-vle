CREATE SCHEMA IF NOT EXISTS course_schema;
CREATE SCHEMA IF NOT EXISTS submission_schema;

CREATE TABLE IF NOT EXISTS course_schema.courses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(255) NOT NULL,
    teacher_id VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS course_schema.materials (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    course_id UUID NOT NULL REFERENCES course_schema.courses(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL DEFAULT '',
    type VARCHAR(20) NOT NULL CHECK (type IN ('file','link')),
    url TEXT NOT NULL,
    created_by VARCHAR(255) NOT NULL DEFAULT '',
    original_filename VARCHAR(255) NOT NULL DEFAULT '',
    storage_filename VARCHAR(255) NOT NULL DEFAULT '',
    content_type VARCHAR(150),
    file_size BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS course_schema.enrollments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    course_id UUID NOT NULL REFERENCES course_schema.courses(id) ON DELETE CASCADE,
    student_id VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT unique_course_student UNIQUE (course_id, student_id)
);
CREATE TABLE IF NOT EXISTS submission_schema.assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    course_id UUID NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    due_at TIMESTAMPTZ,
    created_by VARCHAR(255) NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS submission_schema.submissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    assignment_id UUID NOT NULL REFERENCES submission_schema.assignments(id) ON DELETE CASCADE,
    student_id VARCHAR(255) NOT NULL,
    original_filename VARCHAR(255) NOT NULL DEFAULT '',
    storage_filename VARCHAR(255) NOT NULL DEFAULT '',
    content_type VARCHAR(150),
    file_size BIGINT NOT NULL DEFAULT 0,
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT unique_latest_submission UNIQUE (assignment_id, student_id)
);
