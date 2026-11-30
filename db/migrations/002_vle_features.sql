-- Apply to an existing vle_db once. Safe to run repeatedly.
ALTER TABLE course_schema.materials ADD COLUMN IF NOT EXISTS title VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE course_schema.materials ADD COLUMN IF NOT EXISTS created_by VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE course_schema.materials ADD COLUMN IF NOT EXISTS original_filename VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE course_schema.materials ADD COLUMN IF NOT EXISTS storage_filename VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE course_schema.materials ADD COLUMN IF NOT EXISTS content_type VARCHAR(150);
ALTER TABLE course_schema.materials ADD COLUMN IF NOT EXISTS file_size BIGINT NOT NULL DEFAULT 0;
ALTER TABLE submission_schema.assignments ADD COLUMN IF NOT EXISTS description TEXT NOT NULL DEFAULT '';
ALTER TABLE submission_schema.assignments ADD COLUMN IF NOT EXISTS due_at TIMESTAMPTZ;
ALTER TABLE submission_schema.assignments ADD COLUMN IF NOT EXISTS created_by VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE submission_schema.submissions ADD COLUMN IF NOT EXISTS original_filename VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE submission_schema.submissions ADD COLUMN IF NOT EXISTS storage_filename VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE submission_schema.submissions ADD COLUMN IF NOT EXISTS content_type VARCHAR(150);
ALTER TABLE submission_schema.submissions ADD COLUMN IF NOT EXISTS file_size BIGINT NOT NULL DEFAULT 0;

-- Bản skeleton cũ có cột file_url NOT NULL; cột mới dùng storage_filename.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema='submission_schema' AND table_name='submissions' AND column_name='file_url'
    ) THEN
        ALTER TABLE submission_schema.submissions ALTER COLUMN file_url DROP NOT NULL;
    END IF;
END $$;
