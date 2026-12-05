# VioletWall - GUI layer

Java Swing GUI for VioletWall. One `MainGUI` window that switches panels with `CardLayout`.

## Folders

| Folder | What | Owner |
|---|---|---|
| `src/gui/` | `MainGUI`, the 8 panels, `Main` (entry point), `PostListView` + `UiKit` (GUI helpers) | GUI |
| `src/model/` | `User`, `Post`, `Comment`, `Report` + enums `Role`, `PostStatus`, `ReportStatus`, `Category` | shared |
| `src/stub/` | **Temporary** in-memory `DataManager` so the GUI runs before the real one exists | delete when the real DataManager is merged |

All classes are in the default package (no `package` line), matching the class diagram.

## Run

```bash
mkdir -p out
javac -d out $(find src -name '*.java')
java -cp out Main
```

Demo accounts (stub only): `alice / alice123`, `bob / bob123` (students), `admin / admin123` (administrator).

## What the GUI expects from DataManager

Every public method in the class diagram is used with exactly that signature, plus a few agreements:

1. **`public User getCurrentUser()`** - new method, not in the diagram. Used to show the Delete button only on your own posts and to show who is signed in.
2. **`getPosts(int categoryId)`** - `0` means all categories; otherwise `Category.ordinal() + 1` (ACADEMICS=1, CAMPUS_LIFE=2, CAREER_OPPORTUNITIES=3, GENERAL_DISCUSSION=4).
3. **`searchPosts(keyword, null)`** - `null` category means search all categories.
4. **`toggleLike(postId)`** returns the new like count, or `-1` on failure. The GUI flips the liked state itself.
5. **Return `null` / `false` on failure** (`createPost`, `addComment`, `getPostDetails`, `login`, ...). The GUI shows the error message.
6. **`Post` objects from `getPostDetails`** must have `comments`, `liked` (for the current user), `likeCount` and `publicAuthorName` (`"Anonymous"` if anonymous) filled in. List methods need at least `likeCount` and `publicAuthorName`.
7. **`Report` objects from `getPendingReports` / `getReportDetails`** must have `post` filled in.
8. **`Main` creates `new DataManager()`** - change that one line if the real constructor takes arguments (e.g. a `Database`).

Model getters follow standard naming (`getPostId()`, `isAnonymous()`, `isCommentsEnabled()`, ...). See `src/model/`.

## Known gap

`Comment` has no author name, so non-anonymous comments show as "Student #id" ("You" for your own). If you want real usernames, add `publicAuthorName` to `Comment` the same way `Post` has it.
