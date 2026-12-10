# Gitlet Design Document

**Name**: Chuang Yao

## Classes and Data Structures

### Repository

#### files

##### staging(TO_ADD, TO_REMOVE)
* dievide add and remove
* TO_ADD:hashmap(filename -> blobhash)
* TO_REMOVE:hashset(filename)

##### commits
* name: sha1 hash
* content(Commit Object)

##### blob
* name: sha1 hash
* content(String)

##### brancch
* hashmap of branches(name -> head commit)

##### head
* head commit id

##### active_branch
* name of the active branch


### Commit

#### variables
* String message
* Date timestamp
* String parent
* pointers to blobs(HashMap)

#### methods
* Commit(timestamp, message, parent)
* saveCommit(store in txt with name of hash)
* getHash
* getLog
* Static getCommit(String)
* overWriteCWD


## Algorithms

### setupRepo
* create the directories
* create initial commit
* set head pointer

### add
* check file exists in CWD
* check if the added version is identical to the one stored in head commit
* check if the file is staged for removal
* read content as string
* create blob for content
* store hash for blob(HashMap) in staging area

### remove
* check if the file is satged for addition
* check if the file is tracked in head commit
* delete local file in CWD
* update staging area for removal(Hashset)
* if neither staged or tracked, print error

### commit
* check staging area
* instantiate new Commit(inheriting files from Head)
* remove the keys staged for removal  
* merge the HashMap with that in staging for add
* * make pointers(key:filename, value: sha1 hash)
* save the new commit
* update head, current branch pointer

### log
* get current head
* print iteratively each getLog()

### global_log
* get all the commitId from directory
* iterate through them and yield log

### find
* get all the commitId from directory
* iterate through them checking for the same message
* update the boolean hasMessage if message exists
* check the boolean after iteration

### status
#### print branches
* print the active branch with star
* iterate throught he keyset of branch map, print all the branches except for the active branch
#### print add
* print the keyset of add(HashMap)
#### print remove
* print the HashSet of remove

### checkout
#### checkout commit file
* get the full commit ID
* get the commit object and the file
* read out content and overwrite local version
#### checkout branch
* check branch exists
* check not the active branch
* check for untracked file
* arbitrary checkout
* update active branch
#### arbitrary checkout(helper)
* get the given commit and head commit
* iterate through files tracked by head commit
* if not tracked by given commit, delete
* if tracked by given commit, overwrite
* update head commit
* clear staging area

### branch
* check branch exists
* update map of branches

### remove branch
* check branch exists
* check if it's the active branch
* remove the key from map of branches
* update branch map

### reset
* check untracted file
* arbitrary checkout
* update map of branches

### merge
* check failure cases
* identify splitpoint
* two special cases of splitpoint
* iterate through every file tracked by the splitpoint and check for files that are
  - not modified in head and untracked in given commit
    - remove
  - modified in given and unmodified in head
    - checkout given commit version
    - staged for addition
  - modified in given and head in different ways
    - handle conflict
* iterate through the files trcked by given commit and check for files that are
  - untracked in both splitpoint and head
    - checkout given commit verison
    - stage for addition
  - untracked in splitpoint and modified in head
    - handle conflict
* make commit or print conflict    

### findSplitPoint
* have all the ancestors of given branch stored in a set
* create a new deque
* put the current head commit in the deque
* do the following iteration
   - remove the first commit from deque
   - if this commit is in the set, return it
   - if not, put all the parent of this commit to the end of the deque
  
### getAllPArents
* takes in a commitId
* create a new set
* add the commit to the set
* if it has no more parent, return
* else call the function recursively on its parent(s)

## Persistence
### structure of .gitlet
 /.gitlet
  - /staging area
     - to_add
     - to_delete
  - /commits
  - /blob
  - head
  - branches
  - active_branch

### data stored
* HashMap of things to add stored in "to_add"(filename in CWD -> filename in blob)
* HashSet of things to remove stored in "to_remove"(filename in CWD)
* Commits object written into individual files and stored in "commits"(filename: sha1 hash of commit)
* Versions of files added stored in "blob" as individual files(filename: sha1 hash of contents)
* Sha1 hash of the head commit written into "head"
* The HashMap of all the branches written into "branches"(branch name -> the current commit of each branch)
* The active branch written into "active_branch"