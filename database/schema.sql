-- enable foreign keys here and on each connection opened by the Java app
PRAGMA foreign_keys = ON;
BEGIN TRANSACTION;

-- USER
-- students and administrators sign in with a username and password
CREATE TABLE users (
    id            INTEGER PRIMARY KEY,
    username      TEXT NOT NULL COLLATE NOCASE UNIQUE
                  CHECK (length(trim(username)) > 0 AND username = trim(username)),
    password_hash TEXT NOT NULL CHECK (length(password_hash) > 0),
    role          TEXT NOT NULL DEFAULT 'student' CHECK (role IN ('student', 'admin'))
);

-- CATEGORIES
-- each post belongs to one of the forum's discussion categories
CREATE TABLE categories (
    id   INTEGER PRIMARY KEY,
    name TEXT NOT NULL COLLATE NOCASE UNIQUE CHECK (length(trim(name)) > 0)
);

INSERT INTO categories (name) VALUES
    ('Academics'),
    ('Campus Life'),
    ('Career & Opportunities'),
    ('General Discussion');

-- POSTS
CREATE TABLE posts (
    id                INTEGER PRIMARY KEY,
    author_id         INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    category_id       INTEGER NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
    title             TEXT NOT NULL CHECK (length(trim(title, char(9,10,11,12,13,32))) > 0),
    body              TEXT NOT NULL CHECK (length(trim(body, char(9,10,11,12,13,32))) > 0),
    is_anonymous      INTEGER NOT NULL DEFAULT 0 CHECK (is_anonymous IN (0, 1)),
    comments_enabled  INTEGER NOT NULL DEFAULT 1 CHECK (comments_enabled IN (0, 1)),
    created_at        TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    author_deleted_at TEXT
);

-- COMMENTS
-- each comment belongs to a post and records who wrote it and when
CREATE TABLE comments (
    id           INTEGER PRIMARY KEY,
    post_id      INTEGER NOT NULL REFERENCES posts(id) ON DELETE RESTRICT,
    author_id    INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    body         TEXT NOT NULL CHECK (length(trim(body)) > 0),
    is_anonymous INTEGER NOT NULL DEFAULT 0 CHECK (is_anonymous IN (0, 1)),
    created_at   TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- POST_LIKES
-- a user can like a given post once
CREATE TABLE post_likes (
    post_id INTEGER NOT NULL REFERENCES posts(id) ON DELETE RESTRICT,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    PRIMARY KEY (post_id, user_id)
);

-- REPORTS
-- reporter_id identifies the user who filed the report
-- a user may report the same post more than once; each report keeps its own reason
-- reviewed_by stays NULL until an administrator records a decision
CREATE TABLE reports (
    id          INTEGER PRIMARY KEY,
    post_id     INTEGER NOT NULL REFERENCES posts(id) ON DELETE RESTRICT,
    reporter_id INTEGER NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    reason      TEXT NOT NULL CHECK (length(trim(reason)) > 0),
    created_at  TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decision    TEXT CHECK (decision IN ('dismiss', 'remove')),
    reviewed_by INTEGER REFERENCES users(id) ON DELETE RESTRICT,
    reviewed_at TEXT,
    CHECK (
        (decision IS NULL AND reviewed_by IS NULL AND reviewed_at IS NULL)
        OR
        (decision IS NOT NULL AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL)
    )
);

CREATE INDEX posts_by_category ON posts (category_id, created_at DESC, id DESC)
    WHERE author_deleted_at IS NULL;
CREATE INDEX posts_by_recency ON posts (created_at DESC, id DESC)
    WHERE author_deleted_at IS NULL;
CREATE INDEX comments_by_post ON comments (post_id, created_at, id);
CREATE INDEX pending_reports ON reports (created_at, id) WHERE decision IS NULL;
CREATE INDEX removed_posts ON reports (post_id) WHERE decision = 'remove';


-- browsing and search show only posts that are still visible
-- a NULL author_username tells the GUI to display "Anonymous"
CREATE VIEW visible_posts AS
SELECT p.id, p.category_id, p.title, p.body, p.is_anonymous, p.comments_enabled,
       p.created_at, CASE WHEN p.is_anonymous = 0 THEN u.username END AS author_username
FROM posts AS p
JOIN users AS u ON u.id = p.author_id
WHERE p.author_deleted_at IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM reports AS r WHERE r.post_id = p.id AND r.decision = 'remove'
  );

CREATE TRIGGER comments_require_open_post
BEFORE INSERT ON comments
WHEN NOT EXISTS (
    SELECT 1 FROM visible_posts WHERE id = NEW.post_id AND comments_enabled = 1
)
BEGIN
    SELECT RAISE(ABORT, 'Post is unavailable or comments are disabled');
END;

CREATE TRIGGER likes_require_visible_post
BEFORE INSERT ON post_likes
WHEN NOT EXISTS (SELECT 1 FROM visible_posts WHERE id = NEW.post_id)
BEGIN
    SELECT RAISE(ABORT, 'Post is unavailable for likes');
END;

CREATE TRIGGER reports_require_visible_post
BEFORE INSERT ON reports
BEGIN
    SELECT RAISE(ABORT, 'A new report must be pending') WHERE NEW.decision IS NOT NULL;
    SELECT RAISE(ABORT, 'Post is unavailable for reports')
    WHERE NOT EXISTS (SELECT 1 FROM visible_posts WHERE id = NEW.post_id);
END;

CREATE TRIGGER reports_validate_review
BEFORE UPDATE OF decision, reviewed_by, reviewed_at ON reports
BEGIN
    SELECT RAISE(ABORT, 'Report has already been reviewed') WHERE OLD.decision IS NOT NULL;
    SELECT RAISE(ABORT, 'Reviewer must be an administrator')
    WHERE NEW.reviewed_by IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM users WHERE id = NEW.reviewed_by AND role = 'admin'
    );
END;

COMMIT;
