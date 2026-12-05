
public class Main {
    
    public static void main(String[] args) {
        Database db = new Database();
        System.out.println("Connected to local SQLite.");

        String title = "OOP study group";
        String content = "Anyone interested in reviewing Java interfaces together on Friday?";
        Category category = Category.ACADEMICS;
        boolean anonymous = false;
        boolean commentsEnabled = true;
        int authorId = 1;

        boolean insert_success = db.insertAccount("Aaron", "123", Role.STUDENT);

        if (insert_success){
            System.out.println("insert successfully.");
        } else{
            System.out.println("fail to insert");
        }
        
        Post post = db.insertPost(title, content, category, anonymous, commentsEnabled, authorId);
        if (post == null) {
            throw new IllegalStateException("insertPost did not save the test post.");
        }

        System.out.println("insertPost passed: " + title);
    }
}
