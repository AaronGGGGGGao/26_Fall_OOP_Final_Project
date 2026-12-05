import java.sql.*;
import java.util.List;


public class Database {
    private Connection connection;

    public List<Post> findVisiblePosts(int CategoryId){

    }

    public Post findPostDetails(int postId, int userId){

    }

    public List<Post> findMatchingVisiblePosts(String keyword, Category category){

    }

    public Post insertPost(String title, String content, Category category, 
                            boolean anonymous, boolean commentsEnabled,
                            int authorId)
    {
        
    }

    public List<Post> findVisiblePostsByAuthor(int userId){

    }

    public boolean markPostDeleted(int postId){

    }


    public boolean hasLike(int userId, int postId){

    }

    public boolean insertLike(int userId, int postId){

    }

    public boolean deleteLike(int userId, int postId){

    }

    public int countLikes(int postId){

    }

    public Comment insertComment(int postId, int authorId, String content, boolean anonymous){

    }

    public int insertPendingReport(int postId, int reporterId, String reason){

    }

    public List<Report> findPendingReports(){

    }

    public Report findReportWithPost(int reportId){

    } 

    boolean markReportProcessed(int reportId){

    }

    public boolean removePostAndProcessReport(int postId, int reportId){

    }

    public boolean isUsernameAvailable(String username){

    }

    public boolean insertAccount(String username, String passwordHash, Role role){

    }

    public User findAccountByUsername(String username){

    }
}
