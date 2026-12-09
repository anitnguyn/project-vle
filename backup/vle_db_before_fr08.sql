--
-- PostgreSQL database dump
--

\restrict jK1AvaWfIbYaXtAA3r4th4PW8EMb7goBtLJ5puOvLeVkj1EMoCeImyrlE27qrXP

-- Dumped from database version 16.16 (Debian 16.16-1.pgdg13+1)
-- Dumped by pg_dump version 16.16 (Debian 16.16-1.pgdg13+1)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: course_schema; Type: SCHEMA; Schema: -; Owner: postgres
--

CREATE SCHEMA course_schema;


ALTER SCHEMA course_schema OWNER TO postgres;

--
-- Name: submission_schema; Type: SCHEMA; Schema: -; Owner: postgres
--

CREATE SCHEMA submission_schema;


ALTER SCHEMA submission_schema OWNER TO postgres;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: courses; Type: TABLE; Schema: course_schema; Owner: postgres
--

CREATE TABLE course_schema.courses (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    code character varying(50) NOT NULL,
    name character varying(255) NOT NULL,
    teacher_id character varying(255) NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE course_schema.courses OWNER TO postgres;

--
-- Name: enrollments; Type: TABLE; Schema: course_schema; Owner: postgres
--

CREATE TABLE course_schema.enrollments (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    course_id uuid NOT NULL,
    student_id character varying(255) NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE course_schema.enrollments OWNER TO postgres;

--
-- Name: materials; Type: TABLE; Schema: course_schema; Owner: postgres
--

CREATE TABLE course_schema.materials (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    course_id uuid NOT NULL,
    title character varying(255) DEFAULT ''::character varying NOT NULL,
    type character varying(20) NOT NULL,
    url text NOT NULL,
    created_by character varying(255) DEFAULT ''::character varying NOT NULL,
    original_filename character varying(255) DEFAULT ''::character varying NOT NULL,
    storage_filename character varying(255) DEFAULT ''::character varying NOT NULL,
    content_type character varying(150),
    file_size bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT materials_type_check CHECK (((type)::text = ANY ((ARRAY['file'::character varying, 'link'::character varying])::text[])))
);


ALTER TABLE course_schema.materials OWNER TO postgres;

--
-- Name: assignments; Type: TABLE; Schema: submission_schema; Owner: postgres
--

CREATE TABLE submission_schema.assignments (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    course_id uuid NOT NULL,
    title character varying(255) NOT NULL,
    description text DEFAULT ''::text NOT NULL,
    due_at timestamp with time zone,
    created_by character varying(255) DEFAULT ''::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE submission_schema.assignments OWNER TO postgres;

--
-- Name: submissions; Type: TABLE; Schema: submission_schema; Owner: postgres
--

CREATE TABLE submission_schema.submissions (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    assignment_id uuid NOT NULL,
    student_id character varying(255) NOT NULL,
    original_filename character varying(255) DEFAULT ''::character varying NOT NULL,
    storage_filename character varying(255) DEFAULT ''::character varying NOT NULL,
    content_type character varying(150),
    file_size bigint DEFAULT 0 NOT NULL,
    submitted_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


ALTER TABLE submission_schema.submissions OWNER TO postgres;

--
-- Data for Name: courses; Type: TABLE DATA; Schema: course_schema; Owner: postgres
--

COPY course_schema.courses (id, code, name, teacher_id, created_at) FROM stdin;
71ea5c3c-1778-4dee-aba7-72c387072f45	JAVA101	Lập trình Java cơ bản	79026b69-c022-40ea-93a4-bc90c50e9a8f	2026-12-02 18:16:19.093494+00
53ad0d9f-6a22-4db2-bdcf-0a53b3f34da1	PHP102	Lập trình web	a0c568a8-e305-4518-b8f7-457a9b764974	2026-12-09 12:57:15.891557+00
\.


--
-- Data for Name: enrollments; Type: TABLE DATA; Schema: course_schema; Owner: postgres
--

COPY course_schema.enrollments (id, course_id, student_id, created_at) FROM stdin;
2e11e0d4-5b20-4ef0-a6b0-3372fc4c20b8	71ea5c3c-1778-4dee-aba7-72c387072f45	45757858-94cc-4bd3-80b9-c5c86c253ee9	2026-12-02 18:28:21.8037+00
c04fcec6-5afb-4573-bd47-23c5bbe0eda9	53ad0d9f-6a22-4db2-bdcf-0a53b3f34da1	45757858-94cc-4bd3-80b9-c5c86c253ee9	2026-12-09 12:59:12.031105+00
\.


--
-- Data for Name: materials; Type: TABLE DATA; Schema: course_schema; Owner: postgres
--

COPY course_schema.materials (id, course_id, title, type, url, created_by, original_filename, storage_filename, content_type, file_size, created_at) FROM stdin;
2c16f7a5-102e-46c3-9a07-fb12d7dab354	53ad0d9f-6a22-4db2-bdcf-0a53b3f34da1	Tài liệu PHP	link	https://codegym.vn/blog/tai-lieu-lap-trinh-web-php-can-ban-cho-nguoi-moi/	a0c568a8-e305-4518-b8f7-457a9b764974			\N	0	2026-12-09 13:01:22.22394+00
\.


--
-- Data for Name: assignments; Type: TABLE DATA; Schema: submission_schema; Owner: postgres
--

COPY submission_schema.assignments (id, course_id, title, description, due_at, created_by, created_at) FROM stdin;
ba387e70-3c24-4142-a3d0-7a1e39c0a8ba	53ad0d9f-6a22-4db2-bdcf-0a53b3f34da1	BT PHP buổi 1	Viết trang web kết nối host PHP	\N	a0c568a8-e305-4518-b8f7-457a9b764974	2026-12-09 13:08:43.968581+00
\.


--
-- Data for Name: submissions; Type: TABLE DATA; Schema: submission_schema; Owner: postgres
--

COPY submission_schema.submissions (id, assignment_id, student_id, original_filename, storage_filename, content_type, file_size, submitted_at) FROM stdin;
4bc9a431-78a6-4a5e-a0be-5e922e2a51ae	ba387e70-3c24-4142-a3d0-7a1e39c0a8ba	45757858-94cc-4bd3-80b9-c5c86c253ee9	BaiTapPHP.txt	176c029f-cf9a-4daa-b928-f05d1cb6dc9b.txt	text/plain	174	2026-12-09 13:12:26.526262+00
\.


--
-- Name: courses courses_code_key; Type: CONSTRAINT; Schema: course_schema; Owner: postgres
--

ALTER TABLE ONLY course_schema.courses
    ADD CONSTRAINT courses_code_key UNIQUE (code);


--
-- Name: courses courses_pkey; Type: CONSTRAINT; Schema: course_schema; Owner: postgres
--

ALTER TABLE ONLY course_schema.courses
    ADD CONSTRAINT courses_pkey PRIMARY KEY (id);


--
-- Name: enrollments enrollments_pkey; Type: CONSTRAINT; Schema: course_schema; Owner: postgres
--

ALTER TABLE ONLY course_schema.enrollments
    ADD CONSTRAINT enrollments_pkey PRIMARY KEY (id);


--
-- Name: materials materials_pkey; Type: CONSTRAINT; Schema: course_schema; Owner: postgres
--

ALTER TABLE ONLY course_schema.materials
    ADD CONSTRAINT materials_pkey PRIMARY KEY (id);


--
-- Name: enrollments unique_course_student; Type: CONSTRAINT; Schema: course_schema; Owner: postgres
--

ALTER TABLE ONLY course_schema.enrollments
    ADD CONSTRAINT unique_course_student UNIQUE (course_id, student_id);


--
-- Name: assignments assignments_pkey; Type: CONSTRAINT; Schema: submission_schema; Owner: postgres
--

ALTER TABLE ONLY submission_schema.assignments
    ADD CONSTRAINT assignments_pkey PRIMARY KEY (id);


--
-- Name: submissions submissions_pkey; Type: CONSTRAINT; Schema: submission_schema; Owner: postgres
--

ALTER TABLE ONLY submission_schema.submissions
    ADD CONSTRAINT submissions_pkey PRIMARY KEY (id);


--
-- Name: submissions unique_latest_submission; Type: CONSTRAINT; Schema: submission_schema; Owner: postgres
--

ALTER TABLE ONLY submission_schema.submissions
    ADD CONSTRAINT unique_latest_submission UNIQUE (assignment_id, student_id);


--
-- Name: enrollments enrollments_course_id_fkey; Type: FK CONSTRAINT; Schema: course_schema; Owner: postgres
--

ALTER TABLE ONLY course_schema.enrollments
    ADD CONSTRAINT enrollments_course_id_fkey FOREIGN KEY (course_id) REFERENCES course_schema.courses(id) ON DELETE CASCADE;


--
-- Name: materials materials_course_id_fkey; Type: FK CONSTRAINT; Schema: course_schema; Owner: postgres
--

ALTER TABLE ONLY course_schema.materials
    ADD CONSTRAINT materials_course_id_fkey FOREIGN KEY (course_id) REFERENCES course_schema.courses(id) ON DELETE CASCADE;


--
-- Name: submissions submissions_assignment_id_fkey; Type: FK CONSTRAINT; Schema: submission_schema; Owner: postgres
--

ALTER TABLE ONLY submission_schema.submissions
    ADD CONSTRAINT submissions_assignment_id_fkey FOREIGN KEY (assignment_id) REFERENCES submission_schema.assignments(id) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

\unrestrict jK1AvaWfIbYaXtAA3r4th4PW8EMb7goBtLJ5puOvLeVkj1EMoCeImyrlE27qrXP

