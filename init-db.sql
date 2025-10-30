-- Initialize database for AEM Form Submissions
-- This script is automatically executed when the PostgreSQL container starts

-- Create form_submissions table
CREATE TABLE IF NOT EXISTS form_submissions (
    id SERIAL PRIMARY KEY,
    form_name VARCHAR(255) NOT NULL,
    submission_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    form_data JSONB NOT NULL,
    user_agent TEXT,
    ip_address VARCHAR(45),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for better query performance
CREATE INDEX IF NOT EXISTS idx_form_submissions_form_name ON form_submissions(form_name);
CREATE INDEX IF NOT EXISTS idx_form_submissions_date ON form_submissions(submission_date);
CREATE INDEX IF NOT EXISTS idx_form_submissions_form_data ON form_submissions USING GIN(form_data);

-- Create function to automatically update updated_at timestamp
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- Create trigger to update updated_at on row modification
DROP TRIGGER IF EXISTS update_form_submissions_updated_at ON form_submissions;
CREATE TRIGGER update_form_submissions_updated_at
    BEFORE UPDATE ON form_submissions
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- Insert some sample data for testing
INSERT INTO form_submissions (form_name, form_data, user_agent, ip_address) VALUES
(
    'registration',
    '{"fullName": "John Doe", "email": "john.doe@example.com", "age": 30, "country": "italy", "gender": "male"}',
    'Mozilla/5.0 (Test Data)',
    '127.0.0.1'
),
(
    'contact',
    '{"name": "Jane Smith", "email": "jane.smith@example.com", "subject": "general", "message": "This is a test message", "priority": "medium"}',
    'Mozilla/5.0 (Test Data)',
    '127.0.0.1'
);

-- Grant necessary permissions
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO formuser;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO formuser;
