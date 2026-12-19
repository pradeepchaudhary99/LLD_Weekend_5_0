



/* Understand the problem */

/* Functional Requirements */

/*
1. create files and directories 
2. Read and Write file content
3. List directory contents (ls)
4. Delete files and directories (rm)
5. Search files by name 
6. Support absoulte paths

*/

/* Non-Functional Requirements */
/*
    Extensibility
    SOLID Principles
    Thread-safety
    ..
    .
    .
*/


/*
Core Entities:


FileSystemNode <Interface>
FileNode
DirectoryNode
FileSystem 

...... 
*/

import java.util.Map;

abstract class FileSystemNode{
    String name;
    Directory parent;
    long createdAt;
    long modifiedAt;

    abstract void rename();
    abstract void remove();
    abstract int getSize();
}

class File extends FileSystemNode{
    String content;

    String read(){
        return content;
    }

    void write(String content){
        //
    }

    int getSize(){
        return content.length();
    }
}


class Directory extends FileSystemNode{
    Map<String, FileSystemNode> children;

    void addChild(FileSystemNode node);

    void removeChild(String name);

    FileSystemNode getChild(String name);

    int getSize(){
        int size = 0;

        for(String key : children.getKeySet()){
            size += children.get(key).getSize();
        }
        return size;
    }

}

class FileSystem{

    Directory root; 

    Directory pwd; 

    void mkdir(String path);

    void createFile(String path);

    void write(String path, String content);

    void delete(String path, boolean recursive);
    
    private FileSystemNode resolvePath(String path);
        .split()
        traverse on the path one by one 
        // get the parent node 
        // add the child there...


}


public class FIle_System_ {
    
}
