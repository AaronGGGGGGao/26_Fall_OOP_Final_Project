# VioletWall

Java Swing GUI for VioletWall. One `MainGUI` window that switches panels with `CardLayout`.

## Folders

| Folder | What | Owner |
|---|---|---|
| `src/violetwall/gui/` | `MainGUI`, the 8 panels, `Main` (entry point), `PostListView` + `UiKit` (GUI helpers) | GUI |
| `src/violetwall/model/` | `User`, `Post`, `Comment`, `Report` + enums `Role`, `PostStatus`, `ReportStatus`, `Category` | shared |
| `src/violetwall/logic/` | `DataManager` and session logic | logic |
| `src/violetwall/data/` | `Database` and SQLite queries | database |

## Run

From the project root with JDK 21:

```bash
mkdir -p out
find src -name '*.java' -print0 | xargs -0 javac -cp lib/sqlite-jdbc.jar -d out
java -cp "out:lib/sqlite-jdbc.jar" violetwall.gui.Main
```

The first launch creates `database/violetwall.db`. Use Register to create a student account.

### Administrator accounts

Registration only creates students. On launch, the app creates these administrator accounts if they don't exist yet:

| Username | Password |
|---|---|
| `admin1` | `654321` |
| `admin2` | `132435` |

Log in with either one to open the Pending Reports screen. The list lives in `DEFAULT_ADMINS` in `DataManager`. To make another account an administrator, run `sqlite3 database/violetwall.db "UPDATE users SET role='admin' WHERE username='NAME';"`.

## What the GUI expects from DataManager

Every public method in the class diagram is used with exactly that signature, plus a few agreements:

1. **`public User getCurrentUser()`** - new method, not in the diagram. Used to show the Delete button only on your own posts and to show who is signed in.
2. **`getPosts(int categoryId)`** - `0` means all categories; otherwise `Category.ordinal() + 1` (ACADEMICS=1, CAMPUS_LIFE=2, CAREER_OPPORTUNITIES=3, GENERAL_DISCUSSION=4).
3. **`searchPosts(keyword, null)`** - `null` category means search all categories.
4. **`toggleLike(postId)`** returns the new like count, or `-1` on failure. The GUI flips the liked state itself.
5. **Return `null` / `false` on failure** (`createPost`, `addComment`, `getPostDetails`, `login`, ...). The GUI shows the error message.
6. **`Post` objects from `getPostDetails`** must have `comments`, `liked` (for the current user), `likeCount` and `publicAuthorName` (`"Anonymous"` if anonymous) filled in. List methods need at least `likeCount` and `publicAuthorName`.
7. **`Report` objects from `getPendingReports` / `getReportDetails`** must have `post` filled in.
8. **`Main` creates `new DataManager(new Database())`**, so every panel uses the SQLite-backed instance.

Model getters follow standard naming (`getPostId()`, `isAnonymous()`, `isCommentsEnabled()`, ...). See `src/violetwall/model/`.
