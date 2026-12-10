package gitlet;

/** Driver class for Gitlet, a subset of the Git version-control system.
 *  @author Chuang Yao
 */
public class Main {

    /** Usage: java gitlet.Main ARGS, where ARGS contains
     *  <COMMAND> <OPERAND1> <OPERAND2> ... 
     */
    public static void main(String[] args) {
        String remoteName;
        String remoteBranch;

        if (args.length == 0) {
            System.out.println("Please enter a command.");
            System.exit(0);
        }
        String firstArg = args[0];
        if (!firstArg.equals("init") && !Repository.GITLET_DIR.exists()) {
            System.out.println("Not in an initialized Gitlet directory.");
            System.exit(0);
        }
        switch (firstArg) {
            case "init":
                Repository.setupRepo();
                break;
            case "add":
                String filename = args[1];
                Repository.add(filename);
                break;
            case "commit":
                if (args.length == 1 || args[1].length() == 0) {
                    System.out.println("Please enter a commit message.");
                    System.exit(0);
                }
                String message = args[1];
                Repository.commit(message, null);
                break;
            case "log":
                Repository.log();
                break;
            case "checkout":
                if (args.length == 4) {
                    if (!args[2].equals("--")) {
                        System.out.println("Incorrect operands.");
                        System.exit(0);
                    }
                    String commitId = args[1];
                    String fileName = args[3];
                    Repository.checkoutCommit(commitId, fileName);
                } else if (args.length == 3) {
                    if (!args[1].equals("--")) {
                        System.out.println("Incorrect operands.");
                        System.exit(0);
                    }
                    String fileName = args[2];
                    Repository.checkoutFile(fileName);
                } else if (args.length == 2) {
                    String branch = args[1];
                    Repository.checkoutBranch(branch);
                }
                break;
            case "rm":
                String fileName = args[1];
                Repository.remove(fileName);
                break;
            case "global-log":
                Repository.globalLog();
                break;
            case "find":
                String commitMessage = args[1];
                Repository.find(commitMessage);
                break;
            case "status":
                Repository.status();
                break;
            case "branch":
                String name = args[1];
                Repository.branch(name);
                break;
            case "rm-branch":
                String branchName = args[1];
                Repository.removeBranch(branchName);
                break;
            case "reset":
                String commitId = args[1];
                Repository.reset(commitId);
                break;
            case "merge":
                String branchname = args[1];
                Repository.merge(branchname);
                break;
            case "add-remote":
                remoteName = args[1];
                String remotePath = args[2];
                Repository.addRemote(remoteName, remotePath);
                break;
            case "rm-remote":
                remoteName = args[1];
                Repository.removeRemote(remoteName);
                break;
            case "push":
                remoteName = args[1];
                remoteBranch = args[2];
                Repository.push(remoteName, remoteBranch);
                break;
            case "fetch":
                remoteName = args[1];
                remoteBranch = args[2];
                Repository.fetch(remoteName, remoteBranch);
                break;
            case "pull":
                remoteName = args[1];
                remoteBranch = args[2];
                Repository.pull(remoteName, remoteBranch);
                break;
            default:
                System.out.println("No command with that name exists.");
                System.exit(0);
        }
    }
}
