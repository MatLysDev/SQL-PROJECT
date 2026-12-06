CREATE TABLE IF NOT EXISTS applications (
    id INTEGER PRIMARY KEY,
    company TEXT NOT NULL,
    job_title TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'Saved'
        CHECK (status IN ('Saved', 'Applied', 'Interview', 'Offer', 'Rejected')),
    date_applied TEXT
);