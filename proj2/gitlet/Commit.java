package gitlet;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.io.File;
import java.io.Serializable;
import java.util.Date;
import java.util.Locale;

import static gitlet.Utils.*;

/** Represents a gitlet commit object.
 *  does at a high level.
 *
 *  @author Chuang Yao
 */
public class Commit implements Serializable {
    /**
     *
     * List all instance variables of the Commit class here with a useful
     * comment above them describing what that variable represents and how that
     * variable is used. We've provided one example for `message`.
     */

    /** The message of this Commit. */
    private String message;
    private Date timestamp;
    private String parent;
    private String parent2;
    private HashMap<String, String> files;

    public static final File COMMITS_DIR = join(Repository.GITLET_DIR, "commits");



    public Commit(Date timestamp, String message, String parent, String parent2) {
        this.message = message;
        this.timestamp = timestamp;
        this.parent = parent;
        this.parent2 = parent2;
        if (this.parent == null) {
            this.files = new HashMap<>();
        } else {
            this.files = getHeadCommit().files;
        }
    }

    public void saveCommit() {
        String hash = this.getHash();
        File newCommit = join(COMMITS_DIR, hash);
        Utils.writeObject(newCommit, this);
        String active = readContentsAsString(Repository.ACTIVE_BRANCH);
        HashMap<String, String> branches = Repository.getBranches();
        branches.put(active, hash);
        writeObject(Repository.BRANCHES, branches);
        writeContents(Repository.HEAD, hash);
    }

    public String getHash() {
        return Utils.sha1(Utils.serialize(this));
    }

    public static String getLog(String hash) {
        Commit current = getCommit(hash);
        if (current.hasTwoParents()) {
            return ("===\n"
                    + "commit " + hash + "\n"
                    + "Merge: " + current.getParent().substring(0, 7)
                    + " " + current.getParent2().substring(0, 7) + "\n"
                    + "Date: " + current.getTime() + "\n"
                    + current.message + "\n");
        }
        return ("===\n"
                + "commit " + hash + "\n"
                + "Date: " + current.getTime() + "\n"
                + current.message + "\n");
    }

    public String getTime() {
        Locale loc = new Locale("en", "US");
        String pattern = "E MMM d hh:mm:ss yyyy Z";
        SimpleDateFormat dateFormat = new SimpleDateFormat(pattern, loc);
        String date = dateFormat.format(this.timestamp);
        return date;
    }

    public static Commit getCommit(String hash) {
        if (hash == null) {
            return null;
        }
        File commit = join(COMMITS_DIR, hash);
        if (!commit.exists()) {
            System.out.println("No commit with that id exists.");
            System.exit(0);
        }
        return readObject(commit, Commit.class);
    }

    public static String getHeadHash() {
        return readContentsAsString(Repository.HEAD);
    }

    public static Commit getHeadCommit() {
        return getCommit(getHeadHash());
    }

    public void overWriteCWD() {
        for (String filename: this.files.keySet()) {
            String hash = this.files.get(filename);
            File commited = join(Repository.BLOB_DIR, hash);
            File local = join(Repository.CWD, filename);
            String contents = readContentsAsString(commited);
            writeContents(local, contents);
        }
    }

    public static boolean isCommitId(String hash) {
        File commit = join(COMMITS_DIR, hash);
        return commit.exists();
    }

    public String getFile(String fileName) {
        if (this.files == null || !this.files.containsKey(fileName)) {
            return null;
        } else {
            return this.files.get(fileName);
        }
    }

    public String getMessage() {
        return this.message;
    }

    public HashMap<String, String> getFiles() {
        return this.files;
    }

    public boolean tracksFile(String filename) {
        if (this.files.isEmpty()) {
            return false;
        }
        return this.files.containsKey(filename);
    }

    public String getParent() {
        return this.parent;
    }

    public String getParent2() {
        return this.parent2;
    }

    public boolean hasTwoParents() {
        return this.parent2 != null;
    }

    public void add(HashMap<String, String> file) {
        if (this.files == null) {
            this.files = (HashMap<String, String>) file.clone();
        } else {
            this.files.putAll(file);
        }
    }

    public void remove(String filename) {
        this.files.remove(filename);
    }
}
