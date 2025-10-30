# PostgreSQL Integration for AEM Form Submissions

This document explains how to set up and test the PostgreSQL database integration for storing AEM form submissions.

## Overview

The form submission system now includes a test servlet (`FormSubmissionTestServlet`) that saves form data directly to a PostgreSQL database. This provides:

- **Persistent storage** of all form submissions
- **JSONB storage** for flexible form data
- **Query capabilities** for analytics and reporting
- **HikariCP connection pooling** for performance

## Architecture

```
AEM Form Submission
    ↓
FormSubmissionTestServlet (.submitdb.html selector)
    ↓
DatabaseService (HikariCP Connection Pool)
    ↓
FormSubmissionDAO
    ↓
PostgreSQL Database (formdb)
    ↓
Table: form_submissions
    - id (SERIAL)
    - form_name (VARCHAR)
    - submission_date (TIMESTAMP)
    - form_data (JSONB)
    - user_agent (TEXT)
    - ip_address (VARCHAR)
```

## Quick Start with Docker

### Step 1: Start PostgreSQL

From the project root directory:

```bash
cd /home/nicola/claude-sadbox/AEM-Base-Form-Logic

# Start PostgreSQL container
docker-compose up -d

# Check container status
docker-compose ps

# View logs
docker-compose logs -f postgres
```

This will start:
- **PostgreSQL** on `localhost:5432`
  - Database: `formdb`
  - User: `formuser`
  - Password: `formpassword`
- **pgAdmin** on `http://localhost:5050`
  - Email: `admin@localhost.com`
  - Password: `admin`

### Step 2: Verify Database Setup

The database is automatically initialized with the `init-db.sql` script which creates:
- `form_submissions` table
- Indexes for performance
- Sample test data

**Verify via psql:**
```bash
docker exec -it aem-form-postgres psql -U formuser -d formdb

-- List tables
\dt

-- View table structure
\d form_submissions

-- Query sample data
SELECT id, form_name, submission_date FROM form_submissions;

-- Exit
\q
```

**Or via pgAdmin:**
1. Open http://localhost:5050
2. Login with `admin@localhost.com` / `admin`
3. Add New Server:
   - Name: `AEM Forms DB`
   - Host: `postgres` (Docker network) or `localhost` (if accessing from host)
   - Port: `5432`
   - Database: `formdb`
   - Username: `formuser`
   - Password: `formpassword`

## AEM Configuration

### Step 1: Configure Database Connection

1. Navigate to **AEM → Tools → OSGi → Configuration**
2. Find **Database Configuration**
3. Configure:
   - **Database URL**: `jdbc:postgresql://localhost:5432/formdb`
   - **Database User**: `formuser`
   - **Database Password**: `formpassword`
   - **Connection Pool Size**: `10`
   - **Connection Timeout**: `30000` (ms)
4. Save

### Step 2: Verify Service Activation

Check AEM logs for:
```
INFO [DatabaseServiceImpl] Activating DatabaseService with URL: jdbc:postgresql://localhost:5432/formdb
INFO [DatabaseServiceImpl] Database connection pool initialized successfully
INFO [DatabaseServiceImpl] Table 'form_submissions' created or already exists
INFO [DatabaseServiceImpl] Indexes created successfully
```

## Testing the Integration

### Method 1: Test via AEM Form Component

1. **Update Form Component HTL** to use `.submitdb.html` selector:

Edit `container.html` temporarily:
```html
<form class="cmp-form__content"
      method="POST"
      action="${formContainer.resourcePath}.submitdb.html"
      ...>
```

2. **Submit a Form**:
   - Navigate to your AEM page with form
   - Fill out the form
   - Submit
   - Check response for `submissionId`

3. **Verify in Database**:
```sql
SELECT * FROM form_submissions ORDER BY submission_date DESC LIMIT 5;
```

### Method 2: Test via curl

**Submit Form Data:**
```bash
curl -X POST "http://localhost:4502/content/myNMsite/us/en/test-form.submitdb.html" \
  -u admin:admin \
  -d "formName=registration" \
  -d "formSchema={...}" \
  -d "fullName=Test User" \
  -d "email=test@example.com" \
  -d "age=25" \
  -d "country=italy" \
  -d "gender=male"
```

**Get Submission Stats:**
```bash
# Get stats for specific form
curl "http://localhost:4502/content/myNMsite/us/en/test-form.submitdb.html?formName=registration" \
  -u admin:admin

# Get all submissions
curl "http://localhost:4502/content/myNMsite/us/en/test-form.submitdb.html" \
  -u admin:admin
```

### Method 3: Test via Postman

1. **Import Collection** (create manually):
   - **POST** Submit Form
     - URL: `http://localhost:4502/content/myNMsite/us/en/test-form.submitdb.html`
     - Method: POST
     - Auth: Basic (admin/admin)
     - Body: form-data with form fields

   - **GET** Get Stats
     - URL: `http://localhost:4502/content/myNMsite/us/en/test-form.submitdb.html?formName=registration`
     - Method: GET
     - Auth: Basic (admin/admin)

## Database Schema

### Table: form_submissions

| Column | Type | Description |
|--------|------|-------------|
| `id` | SERIAL | Primary key, auto-increment |
| `form_name` | VARCHAR(255) | Name of the form (e.g., 'registration', 'contact') |
| `submission_date` | TIMESTAMP | When the form was submitted |
| `form_data` | JSONB | Complete form data as JSON |
| `user_agent` | TEXT | Browser user agent string |
| `ip_address` | VARCHAR(45) | Client IP address (IPv4 or IPv6) |
| `created_at` | TIMESTAMP | Row creation timestamp |
| `updated_at` | TIMESTAMP | Row last update timestamp (auto-updated) |

**Indexes:**
- `idx_form_submissions_form_name` - Fast lookup by form name
- `idx_form_submissions_date` - Fast sorting by date
- `idx_form_submissions_form_data` - GIN index for JSONB queries

## Querying Form Data

### Basic Queries

**Get all submissions for a form:**
```sql
SELECT
    id,
    form_name,
    submission_date,
    form_data
FROM form_submissions
WHERE form_name = 'registration'
ORDER BY submission_date DESC;
```

**Count submissions by form:**
```sql
SELECT
    form_name,
    COUNT(*) as total_submissions
FROM form_submissions
GROUP BY form_name;
```

**Get submissions from last 24 hours:**
```sql
SELECT *
FROM form_submissions
WHERE submission_date >= NOW() - INTERVAL '24 hours'
ORDER BY submission_date DESC;
```

### JSONB Queries

**Find submissions with specific field value:**
```sql
-- Find all users from Italy
SELECT
    id,
    form_data->>'fullName' as name,
    form_data->>'email' as email,
    submission_date
FROM form_submissions
WHERE form_name = 'registration'
  AND form_data->>'country' = 'italy';
```

**Search in JSONB data:**
```sql
-- Find submissions containing specific text in any field
SELECT *
FROM form_submissions
WHERE form_data::text ILIKE '%john%';
```

**Filter by nested JSONB properties:**
```sql
-- Find users aged between 18 and 30
SELECT
    id,
    form_data->>'fullName' as name,
    (form_data->>'age')::int as age
FROM form_submissions
WHERE form_name = 'registration'
  AND (form_data->>'age')::int BETWEEN 18 AND 30;
```

## Components Created

### 1. DatabaseConfiguration.java
**Location**: `core/src/main/java/com/myNMsite/core/config/DatabaseConfiguration.java`

OSGi configuration for database connection parameters.

### 2. DatabaseService.java + DatabaseServiceImpl.java
**Location**: `core/src/main/java/com/myNMsite/core/services/`

- Manages HikariCP connection pool
- Provides database connections
- Auto-initializes schema on startup
- Health check methods

### 3. FormSubmissionDAO.java
**Location**: `core/src/main/java/com/myNMsite/core/dao/FormSubmissionDAO.java`

Data Access Object with methods:
- `saveFormSubmission()` - Save form data
- `getFormSubmission(id)` - Get by ID
- `getFormSubmissionsByName()` - Get by form name with pagination
- `getSubmissionCount()` - Count submissions
- `getAllSubmissions()` - Get all with pagination
- `deleteFormSubmission()` - Delete by ID

### 4. FormSubmissionTestServlet.java
**Location**: `core/src/main/java/com/myNMsite/core/servlets/FormSubmissionTestServlet.java`

Servlet endpoints:
- **POST** `.submitdb.html` - Submit form and save to database
- **GET** `.submitdb.html?formName=xyz` - Get submission stats

## Troubleshooting

### Error: "Database is not available"

**Check:**
```bash
# Verify PostgreSQL is running
docker-compose ps

# Test connection
psql -h localhost -U formuser -d formdb
```

**Solution:**
```bash
# Restart PostgreSQL
docker-compose restart postgres

# Or recreate
docker-compose down
docker-compose up -d
```

### Error: "Connection refused"

**Cause**: PostgreSQL not accessible from AEM

**Solution**:
1. Check firewall rules
2. Verify port 5432 is not already in use
3. Check Docker network settings

### Error: "password authentication failed"

**Solution**:
1. Verify credentials in OSGi config match `docker-compose.yml`
2. Recreate database:
```bash
docker-compose down -v  # Remove volumes
docker-compose up -d
```

### Check AEM Logs

```bash
tail -f crx-quickstart/logs/error.log | grep -i "database\|postgres\|hikari"
```

Look for:
- Connection pool initialization
- SQL errors
- HikariCP warnings

## Production Considerations

### Security

1. **Credentials**: Use encrypted OSGi configurations
2. **Network**: Use private network, not expose port 5432 publicly
3. **SSL**: Enable SSL for database connections
4. **Permissions**: Use least-privilege database user

### Performance

1. **Connection Pool**: Tune based on load
   ```java
   poolSize = (core_count * 2) + effective_spindle_count
   ```

2. **Indexes**: Monitor slow queries and add indexes as needed

3. **JSONB**: Use JSONB operators for efficient queries

### Monitoring

1. **HikariCP Metrics**: Monitor pool utilization
2. **Database Queries**: Use pgAdmin or pg_stat_statements
3. **Slow Query Log**: Enable in PostgreSQL config

## Cleanup

**Stop and remove containers:**
```bash
docker-compose down

# Remove volumes (deletes all data)
docker-compose down -v
```

## Additional Resources

- [PostgreSQL JSONB Documentation](https://www.postgresql.org/docs/current/datatype-json.html)
- [HikariCP GitHub](https://github.com/brettwooldridge/HikariCP)
- [pgAdmin Documentation](https://www.pgadmin.org/docs/)
