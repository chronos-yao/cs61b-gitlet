package gitlet;

import java.io.File;
import static gitlet.Utils.*;

import java.util.*;
import java.util.regex.Matcher;


/** Represents a gitlet repository.
 *  does at a high level.
 *
 *  /.gitlet
 *  - /staging area
 *     - to_add
 *     - to_delete
 *  - /commits
 *  - /blob
 *  - head
 *  - branches
 *  - active_branch
 *
 *  @author Chuang Yao
 */
public class Repository {
    /**
     *
     * List all instance variables of the Repository class here with a useful
     * comment above them describing what that variable represents and how that
     * variable is used. We've provided two examples for you.
     */

    /** The current working directory. */
    public static final File CWD = new File(System.getProperty("user.dir"));
    /** The .gitlet directory. */
    public static final File GITLET_DIR = join(CWD, ".gitlet");
    public static final File STAGING_AREA = join(GITLET_DIR, "staging_area");
    private static File TO_ADD = join(STAGING_AREA, "to_add");
    private static File TO_REMOVE = join(STAGING_AREA, "to_remove");
    public static final File COMMITS_DIR = join(GITLET_DIR, "commits");
    public static final File BLOB_DIR = join(GITLET_DIR, "blob");
    public static final File HEAD = join(GITLET_DIR, "head");
    public static final File BRANCHES = join(GITLET_DIR, "branches");
    public static final File ACTIVE_BRANCH = join(GITLET_DIR, "active_branch");
    public static final File REMOTES = join(GITLET_DIR, "remotes");

    public static void setupRepo() {
        if (GITLET_DIR.exists()) {
            System.out.println("A Gitlet version-control system"
                    + "already exists in the current directory.");
            return;
        }
        GITLET_DIR.mkdir();
        STAGING_AREA.mkdir();
        COMMITS_DIR.mkdir();
        BLOB_DIR.mkdir();
        Commit initial = new Commit(new Date(0), "initial commit", null, null);
        writeContents(ACTIVE_BRANCH, "master");
        String hash = initial.getHash();
        File newCommit = join(COMMITS_DIR, hash);
        Utils.writeObject(newCommit, initial);
        HashMap<String, String> branches = new HashMap<>();
        branches.put("master", hash);
        writeObject(BRANCHES, branches);
        writeContents(HEAD, hash);
    }

    public static void add(String filename) {
        File fileLocal = join(CWD, filename);
        if (!fileLocal.exists()) {
            System.out.println("File does not exist.");
            System.exit(0);
        }
        String content = readContentsAsString(fileLocal);
        String hash = sha1(content);
        if (TO_REMOVE.exists()) {
            HashSet<String> remove = getRemove();
            if (remove.contains(filename)) {
                unstageRemove(filename);
                return;
            }
        }
        if (tracked(filename)) {
            if (!modified(filename)) {
                unstageAdd(filename);
                return;
            }
        }
        File blob = join(BLOB_DIR, hash);
        writeContents(blob, content);
        HashMap<String, String> add = new HashMap<>();
        if (TO_ADD.exists()) {
            add = getAdd();
        }
        add.put(filename, hash);
        saveAdd(add);
    }

    public static void remove(String filename) {
        if (stagedForAdd(filename)) {
            unstageAdd(filename);
            return;
        }
        if (tracked(filename)) {
            File local = join(CWD, filename);
            if (local.exists()) {
                local.delete();
            }
            HashSet<String> remove = new HashSet<>();
            if (TO_REMOVE.exists()) {
                remove = getRemove();
            }
            remove.add(filename);
            saveRemove(remove);
        } else {
            System.out.println("No reason to remove the file.");
            System.exit(0);
        }
    }

    public static void commit(String message, String parent2) {
        if (!TO_ADD.exists() && !TO_REMOVE.exists()) {
            System.out.println("No changes added to the commit.");
            System.exit(0);
        }
        Date timestamp = new Date();
        String parent = Commit.getHeadHash();
        Commit current = new Commit(timestamp, message, parent, parent2);
        if (TO_REMOVE.exists()) {
            HashSet<String> remove = getRemove();
            for (String filename: remove) {
                current.remove(filename);
            }
            TO_REMOVE.delete();
        }
        if (TO_ADD.exists()) {
            HashMap<String, String> add = getAdd();
            current.add(add);
            TO_ADD.delete();
        }
        current.saveCommit();
    }

    public static void log() {
        String current = Commit.getHeadHash();
        while (current != null) {
            System.out.println(Commit.getLog(current));
            current = Commit.getCommit(current).getParent();
        }

    }

    public static void globalLog() {
        List<String> names = Utils.plainFilenamesIn(COMMITS_DIR);
        for (String hash: names) {
            System.out.println(Commit.getLog(hash));
        }
    }

    public static void find(String message) {
        List<String> names = Utils.plainFilenamesIn(COMMITS_DIR);
        boolean hasMessage = false;
        for (String hash: names) {
            Commit current = Commit.getCommit(hash);
            if (current.getMessage().equals(message)) {
                System.out.println(hash);
                hasMessage = true;
            }
        }
        if (!hasMessage) {
            System.out.println("Found no commit with that message.");
        }
    }

    public static void status() {
        System.out.println("=== Branches ===");
        printBranches();
        System.out.println("\n=== Staged Files ===");
        printAdd();
        System.out.println("\n=== Removed Files ===");
        printRemove();
        System.out.println("\n=== Modifications Not Staged For Commit ===");
        printModified();
        System.out.println("\n=== Untracked Files ===");
        printUntracked();
    }

    private static void printBranches() {
        String active = readContentsAsString(ACTIVE_BRANCH);
        System.out.println("*" + active);
        HashMap<String, String> branches = getBranches();
        for (String name : branches.keySet()) {
            if (!name.equals(active)) {
                System.out.println(name);
            }
        }
    }

    private static void printAdd() {
        if (TO_ADD.exists()) {
            HashMap<String, String> add = getAdd();
            for (String filename: add.keySet()) {
                System.out.println(filename);
            }
        }
    }

    private static void printRemove() {
        if (TO_REMOVE.exists()) {
            HashSet<String> remove = getRemove();
            for (String filename: remove) {
                System.out.println(filename);
            }
        }
    }

    private static void printModified() {
        PriorityQueue<String> modified = getModified();
        while (!modified.isEmpty()) {
            System.out.println(modified.remove());
        }
    }

    private static void printUntracked() {
        PriorityQueue<String> untracked = getUntracked();
        while (!untracked.isEmpty()) {
            System.out.println(untracked.remove());
        }
    }

    //return the modified section in status
    private static PriorityQueue<String> getModified() {
        PriorityQueue<String> modified = new PriorityQueue<>();
        Commit head = Commit.getHeadCommit();
        for (String file: head.getFiles().keySet()) {
            File localVersion = join(CWD, file);
            if (!localVersion.exists()) {
                if (!stagedForRemove(file)) {
                    modified.add(file + " (deleted)");
                }
            } else {
                if (modified(file) && !stagedForAdd(file)) {
                    modified.add(file + " (modified)");
                }
            }
        }
        if (TO_ADD.exists()) {
            HashMap<String, String> add = getAdd();
            for (String file: add.keySet()) {
                File localVersion = join(CWD, file);
                if (!localVersion.exists()) {
                    modified.add(file + " (deleted)");
                } else {
                    String localHash = sha1(readContentsAsString(localVersion));
                    if (!localHash.equals(add.get(file))) {
                        modified.add(file + " (modified)");
                    }
                }
            }
        }
        return modified;
    }

    //return the untracked section in status
    private static PriorityQueue<String> getUntracked() {
        PriorityQueue<String> untracked = new PriorityQueue<>();
        List<String> allLocalStuff = Utils.plainFilenamesIn(CWD);
        for (String file: allLocalStuff) {
            if (!tracked(file) && !stagedForAdd(file)) {
                untracked.add(file);
            }
        }
        return untracked;
    }

    public static void checkoutCommit(String shortId, String fileName) {
        String commitId = shortId;
        if (shortId.length() != 40) {
            commitId = getFullId(shortId);
        }
        Commit current = Commit.getCommit(commitId);
        if (!current.getFiles().containsKey(fileName)) {
            System.out.println("File does not exist in that commit.");
            System.exit(0);
        }
        String hash = current.getFile(fileName);
        File headVersion = join(BLOB_DIR, hash);
        File localVersion = join(CWD, fileName);
        String checkedOut = readContentsAsString(headVersion);
        writeContents(localVersion, checkedOut);
    }

    public static void checkoutFile(String fileName) {
        checkoutCommit(Commit.getHeadHash(), fileName);
    }

    public static void checkoutBranch(String name) {
        HashMap<String, String> branches = getBranches();
        String active = readContentsAsString(ACTIVE_BRANCH);
        if (!branches.containsKey(name)) {
            System.out.println("No such branch exists.");
            System.exit(0);
        } else if (name.equals(active)) {
            System.out.println("No need to checkout the current branch.");
            System.exit(0);
        }
        untrackedWarning(branches.get(name));
        arbitraryCheckout(branches.get(name));
        writeContents(ACTIVE_BRANCH, name);
    }

    public static void branch(String name) {
        HashMap<String, String> branches = getBranches();
        if (branches.containsKey(name)) {
            System.out.println("A branch with that name already exists.");
            System.exit(0);
        }
        String commitId = Commit.getHeadHash();
        branches.put(name, commitId);
        writeObject(BRANCHES, branches);
    }

    public static void removeBranch(String name) {
        HashMap<String, String> branches = getBranches();
        String active = readContentsAsString(ACTIVE_BRANCH);
        if (!branches.containsKey(name)) {
            System.out.println("A branch with that name does not exist.");
            System.exit(0);
        }
        if (name.equals(active)) {
            System.out.println("Cannot remove the current branch.");
            System.exit(0);
        }
        branches.remove(name);
        writeObject(BRANCHES, branches);
    }

    public static void reset(String commitId) {
        HashMap<String, String> branches = getBranches();
        String active = readContentsAsString(ACTIVE_BRANCH);
        untrackedWarning(commitId);
        arbitraryCheckout(commitId);
        branches.put(active, commitId);
        writeObject(BRANCHES, branches);
    }

    public static void merge(String name) {
        if (TO_ADD.exists() || TO_REMOVE.exists()) {
            System.out.println("You have uncommitted changes.");
            System.exit(0);
        }
        HashMap<String, String> branches = getBranches();
        if (!branches.containsKey(name)) {
            System.out.println("A branch with that name does not exist.");
            System.exit(0);
        }
        String headHash = readContentsAsString(HEAD);
        if (headHash.equals(branches.get(name))) {
            System.out.println("Cannot merge a branch with itself.");
            System.exit(0);
        }
        untrackedWarning(branches.get(name));
        String splitHash = findSplitPoint(name);
        if (splitHash.equals(branches.get(name))) {
            System.out.println("Given branch is an ancestor of the current branch.");
            return;
        }
        if (splitHash.equals(headHash)) {
            checkoutBranch(name);
            System.out.println("Current branch fast-forwarded.");
            return;
        }
        String givenHash = branches.get(name);
        Commit headCommit = Commit.getCommit(headHash);
        Commit givenCommit = Commit.getCommit(givenHash);
        Commit splitCommit = Commit.getCommit(splitHash);
        boolean hasConflict = false;
        for (String file: splitCommit.getFiles().keySet()) {
            if (!modified(splitCommit, headCommit, file)) {
                if (!tracked(givenHash, file)) {
                    remove(file);
                } else if (modified(splitCommit, givenCommit, file)) {
                    checkoutCommit(givenHash, file);
                    add(file);
                }
            } else {
                if (modified(splitCommit, givenCommit, file)) {
                    if (modified(headCommit, givenCommit, file)) {
                        handleConflict(givenCommit, headCommit, file);
                        hasConflict = true;
                    }
                }
            }
        }
        for (String file: givenCommit.getFiles().keySet()) {
            if (!tracked(splitHash, file)) {
                if (!tracked(headHash, file)) {
                    checkoutCommit(givenHash, file);
                    add(file);
                } else if (modified(headCommit, givenCommit, file)) {
                    handleConflict(givenCommit, headCommit, file);
                    hasConflict = true;
                }
            }
        }
        if (hasConflict) {
            System.out.println("Encountered a merge conflict.");
        }
        String active = readContentsAsString(ACTIVE_BRANCH);
        String message = "Merged " + name + " into " + active + ".";
        commit(message, givenHash);

    }

    public static HashMap<String, String> getBranches() {
        return (HashMap<String, String>) readObject(BRANCHES, HashMap.class);
    }

    private static HashMap<String, String> getAdd() {
        return (HashMap<String, String>) readObject(TO_ADD, HashMap.class);
    }

    private static HashSet<String> getRemove() {
        return (HashSet<String>) readObject(TO_REMOVE, HashSet.class);
    }

    //save the add hashmap to file
    private static void saveAdd(HashMap<String, String> add) {
        if (add.isEmpty()) {
            TO_ADD.delete();
        } else {
            writeObject(TO_ADD, add);
        }
    }

    //save the remove hashset to file
    private static void saveRemove(HashSet<String> remove) {
        if (remove.isEmpty()) {
            TO_REMOVE.delete();
        } else {
            writeObject(TO_REMOVE, remove);
        }
    }

    //return if the file is tracked by head commit
    private static boolean tracked(String filename) {
        return tracked(Commit.getHeadHash(), filename);
    }

    //return if the file is tracked in given commit
    private static boolean tracked(String commitID, String filename) {
        Commit current = Commit.getCommit(commitID);
        if (current.getFiles() == null) {
            return false;
        } else {
            return current.getFiles().containsKey(filename);
        }
    }

    //return if the versions in two commits are the same
    private static boolean modified(Commit given, Commit current, String filename) {
        if (!current.tracksFile(filename) || !given.tracksFile(filename)) {
            return current.tracksFile(filename) || given.tracksFile(filename);
        }
        return !given.getFile(filename).equals(current.getFile(filename));
    }

    //return if the local file is different from the version in given commit
    private static boolean modified(String commitID, String filename) {
        Commit current = Commit.getCommit(commitID);
        String hash = current.getFile(filename);
        File local = join(CWD, filename);
        File tracked = join(BLOB_DIR, hash);
        return !readContentsAsString(local).equals(readContentsAsString(tracked));
    }

    //return if the local file is different from the version in head commit
    private static boolean modified(String filename) {
        return modified(Commit.getHeadHash(), filename);
    }

    //return if the file is staged for addition
    private static boolean stagedForAdd(String filename) {
        if (!TO_ADD.exists()) {
            return false;
        } else {
            HashMap<String, String> add = getAdd();
            return add.containsKey(filename);
        }
    }

    //return if the file is staged for removal
    private static boolean stagedForRemove(String filename) {
        if (!TO_REMOVE.exists()) {
            return false;
        } else {
            HashSet<String> remove = getRemove();
            return remove.contains(filename);
        }
    }

    //remove the file from staging area for addition
    private static void unstageAdd(String filename) {
        if (TO_ADD.exists()) {
            HashMap<String, String> add = getAdd();
            add.remove(filename);
            saveAdd(add);
        }
    }

    //remove the file from staging area for removal
    private static void unstageRemove(String filename) {
        if (TO_REMOVE.exists()) {
            HashSet<String> remove = getRemove();
            remove.remove(filename);
            saveRemove(remove);
        }
    }

    //arbituary checkout a commit and overwrites the CWD, clear staging area
    //used in checkout branch and reset
    private static void arbitraryCheckout(String commitId) {
        Commit checkedout = Commit.getCommit(commitId);
        Commit head = Commit.getHeadCommit();
        if (!checkedout.getFiles().isEmpty()) {
            for (String file: checkedout.getFiles().keySet()) {
                File local = join(CWD, file);
                String hash = checkedout.getFile(file);
                File checkedVersion = join(BLOB_DIR, hash);
                writeContents(local, readContentsAsString(checkedVersion));
            }
        }
        if (!head.getFiles().isEmpty()) {
            for (String filename : head.getFiles().keySet()) {
                File local = join(CWD, filename);
                if (!tracked(commitId, filename)) {
                    local.delete();
                }
            }
        }
        writeContents(HEAD, commitId);
        TO_REMOVE.delete();
        TO_ADD.delete();
    }

    //check for untracked file warning if the CWD will be overwritten by given commit
    private static void untrackedWarning(String commitId) {
        Commit checkedout = Commit.getCommit(commitId);
        if (!checkedout.getFiles().isEmpty()) {
            for (String filename : checkedout.getFiles().keySet()) {
                File local = join(CWD, filename);
                if (!tracked(filename) && local.exists()) {
                    System.out.println("There is an untracked file in the way"
                            + "; delete it, or add and commit it first.");
                    System.exit(0);
                }
            }
        }
    }

    //find the latest common ancestor of given branch and active branch
    public static String findSplitPoint(String branchName) {
        ArrayDeque<String> fringe = new ArrayDeque<>();
        HashMap<String, String> branches = getBranches();
        String givenHash = branches.get(branchName);
        HashSet<String> parents = getAllParents(givenHash);
        String headHash = Commit.getHeadHash();
        String currentHash = headHash;
        while (!parents.contains(currentHash)) {
            Commit currentCommit = Commit.getCommit(currentHash);
            fringe.addLast(currentCommit.getParent());
            if (currentCommit.hasTwoParents()) {
                fringe.addLast(currentCommit.getParent2());
            }
            currentHash = fringe.removeFirst();
        }
        return currentHash;
    }

    //handle the merge conflict by rewriting the conflicting file
    private static void handleConflict(Commit given, Commit current, String file) {
        String givenContents = "";
        if (given.getFiles().containsKey(file)) {
            File givenVersion = join(BLOB_DIR, given.getFile(file));
            givenContents = readContentsAsString(givenVersion);
        }
        String currentContents = "";
        if (current.getFiles().containsKey(file)) {
            File currentVersion = join(BLOB_DIR, current.getFile(file));
            currentContents = readContentsAsString(currentVersion);
        }
        String newContents = "<<<<<<< HEAD\n"
                            +  currentContents
                            + "=======\n"
                            + givenContents
                            + ">>>>>>>\n";
        File local = join(CWD, file);
        writeContents(local, newContents);
        add(file);
    }

    //get a full commit id for a shortened one
    private static String getFullId(String shortened) {
        List<String> names = Utils.plainFilenamesIn(COMMITS_DIR);
        for (String fullId: names) {
            if (fullId.startsWith(shortened)) {
                return fullId;
            }
        }
        System.out.println("No commit with that id exists.");
        System.exit(0);
        return "I don't know what to put here";
    }

    private static String getParent(String commitId) {
        Commit current = Commit.getCommit(commitId);
        return current.getParent();
    }

    private static String getParent2(String commitId) {
        Commit current = Commit.getCommit(commitId);
        return current.getParent2();
    }

    private static boolean hasTwoParents(String commitId) {
        Commit current = Commit.getCommit(commitId);
        return current.hasTwoParents();
    }

    //get all the ancestors of a given commit
    private static HashSet<String> getAllParents(String commitId) {
        HashSet<String> parents = new HashSet<>();
        parents.add(commitId);
        if (getParent(commitId) == null) {
            return parents;
        } else {
            parents.addAll(getAllParents(getParent(commitId)));
            if (hasTwoParents(commitId)) {
                parents.addAll(getAllParents(getParent2(commitId)));
            }
            return parents;
        }
    }

    public static void addRemote(String name, String path) {
        HashMap<String, String> remotes = new HashMap<>();
        if (REMOTES.exists()) {
            remotes = getRemotes();
            if (remotes.containsKey(name)) {
                System.out.println("A remote with that name already exists.");
                System.exit(0);
            }
        }
        String remotePath = path.replaceAll("/", Matcher.quoteReplacement(File.separator));
        remotes.put(name, remotePath);
        writeObject(REMOTES, remotes);
    }

    public static void removeRemote(String name) {
        if (REMOTES.exists()) {
            HashMap<String, String> remotes = getRemotes();
            if (remotes.containsKey(name)) {
                remotes.remove(name);
                writeObject(REMOTES, remotes);
            } else {
                System.out.println("A remote with that name does not exist.");
                System.exit(0);
            }
        } else {
            System.out.println("A remote with that name does not exist.");
            System.exit(0);
        }
    }

    public static void push(String remoteName, String remoteBranch) {
        if (!inHistory(remoteName)) {
            System.out.println("Please pull down remote changes before pushing.");
            System.exit(0);
        }
        HashMap<String, String> remotes = getRemotes();
        File remote = join(CWD, remotes.get(remoteName));
        if (!remote.exists()) {
            System.out.println("Remote directory not found.");
            System.exit(0);
        }
        copyCommitsAndBlobs(GITLET_DIR, remote);
        String head = readContentsAsString(HEAD);
        File remoteBranches = join(remote, "branches");
        HashMap<String, String> branches = readObject(remoteBranches, HashMap.class);
        branches.put(remoteBranch, head);
        writeObject(remoteBranches, branches);
        writeContents(join(remote, "head"), head);
    }

    public static void fetch(String remoteName, String remoteBranch) {
        HashMap<String, String> remotes = getRemotes();
        File remote = join(CWD, remotes.get(remoteName));
        if (!remote.exists()) {
            System.out.println("Remote directory not found.");
            System.exit(0);
        }
        HashMap<String, String> remoteBranches = getRemoteBranches(remote);
        if (!remoteBranches.containsKey(remoteBranch)) {
            System.out.println("That remote does not have that branch.");
            System.exit(0);
        }
        String remoteHead = remoteBranches.get(remoteBranch);
        copyCommitsAndBlobs(remote, GITLET_DIR);
        HashMap<String, String> branches = getBranches();
        branches.put(remoteName + "/" + remoteBranch, remoteHead);
        writeObject(BRANCHES, branches);
    }

    public static void pull(String remoteName, String  remoteBranch) {
        fetch(remoteName, remoteBranch);
        merge(remoteName + "/" + remoteBranch);
    }

    private static HashMap<String, String> getRemotes() {
        return (HashMap<String, String>) readObject(REMOTES, HashMap.class);
    }

    private static boolean remoteExists(String remoteName) {
        if (REMOTES.exists()) {
            HashMap<String, String> remotes = getRemotes();
            return remotes.containsKey(remoteName);
        } else {
            return false;
        }
    }

    private static boolean inHistory(String remoteName) {
        if (remoteExists(remoteName)) {
            HashMap<String, String> remotes = getRemotes();
            File remote = join(CWD, remotes.get(remoteName));
            if (!remote.exists()) {
                System.out.println("Remote directory not found.");
                System.exit(0);
            }
            String remoteHead = readContentsAsString(join(remote, "head"));
            String head = readContentsAsString(HEAD);
            HashSet<String> historyCommits = getAllParents(head);
            return historyCommits.contains(remoteHead);
        } else {
            System.out.println("A remote with that name does not exist.");
            System.exit(0);
            return false;
        }
    }

    private static void copyCommitsAndBlobs(File from, File to) {
        File localCommits = join(from, "commits");
        File localBlobs = join(from, "blob");
        File remoteCommits = join(to, "commits");
        File remoteBlobs = join(to, "blob");
        List<String> commitNames = Utils.plainFilenamesIn(localCommits);
        for (String fileName: commitNames) {
            Commit current = readObject(join(localCommits, fileName), Commit.class);
            writeObject(join(remoteCommits, fileName), current);
        }
        List<String> blobNames = Utils.plainFilenamesIn(localBlobs);
        for (String fileName: blobNames) {
            String current = readContentsAsString(join(localBlobs, fileName));
            writeContents(join(remoteBlobs, fileName), current);
        }
    }

    private static HashMap<String, String> getRemoteBranches(File remote) {
        return readObject(join(remote, "branches"), HashMap.class);
    }
}
