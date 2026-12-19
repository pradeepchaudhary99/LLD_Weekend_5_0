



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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

abstract class FileSystemNode{
    String name;
    Directory parent;
    long createdAt = System.currentTimeMillis();
    long modifiedAt = createdAt;

    FileSystemNode(String name){
        this.name = name;
    }

    void rename(String newName){
        if(parent != null){
            parent.children.remove(name);
            parent.children.put(newName, this);
        }
        name = newName;
        modifiedAt = System.currentTimeMillis();
    }

    void remove(){
        if(parent != null){
            parent.removeChild(name);
        }
    }

    abstract int getSize();
}

class File extends FileSystemNode{
    String content = "";

    File(String name){
        super(name);
    }

    String read(){
        return content;
    }

    void write(String content){
        this.content = content;
        modifiedAt = System.currentTimeMillis();
    }

    int getSize(){
        return content.length();
    }
}


class Directory extends FileSystemNode{
    Map<String, FileSystemNode> children = new TreeMap<>();

    Directory(String name){
        super(name);
    }

    void addChild(FileSystemNode node){
        node.parent = this;
        children.put(node.name, node);
        modifiedAt = System.currentTimeMillis();
    }

    void removeChild(String name){
        children.remove(name);
        modifiedAt = System.currentTimeMillis();
    }

    FileSystemNode getChild(String name){
        return children.get(name);
    }

    int getSize(){
        int size = 0;

        for(String key : children.keySet()){
            size += children.get(key).getSize();
        }
        return size;
    }

}

class FileSystem{

    Directory root = new Directory(""); 

    void mkdir(String path){
        Directory current = root;
        for(String part : path.split("/")){
            if(part.isEmpty()) continue;
            FileSystemNode child = current.getChild(part);
            if(child == null){
                child = new Directory(part);
                current.addChild(child);
            } else if(!(child instanceof Directory)){
                throw new IllegalArgumentException(part + " is a file");
            }
            current = (Directory) child;
        }
    }

    void createFile(String path){
        int idx = path.lastIndexOf('/');
        Directory parent = (Directory) resolvePath(path.substring(0, idx));
        parent.addChild(new File(path.substring(idx + 1)));
    }

    void write(String path, String content){
        ((File) resolvePath(path)).write(content);
    }

    String read(String path){
        return ((File) resolvePath(path)).read();
    }

    List<String> ls(String path){
        FileSystemNode node = resolvePath(path);
        List<String> names = new ArrayList<>();
        if(node instanceof Directory){
            names.addAll(((Directory) node).children.keySet());
        } else {
            names.add(node.name);
        }
        return names;
    }

    void delete(String path, boolean recursive){
        FileSystemNode node = resolvePath(path);
        if(node == root){
            throw new IllegalArgumentException("Cannot delete root");
        }
        if(node instanceof Directory && !((Directory) node).children.isEmpty() && !recursive){
            throw new IllegalStateException("Directory not empty: " + path);
        }
        node.remove();
    }

    List<String> search(String name){
        List<String> results = new ArrayList<>();
        search(root, "", name, results);
        return results;
    }

    private void search(Directory dir, String dirPath, String name, List<String> results){
        for(FileSystemNode child : dir.children.values()){
            String childPath = dirPath + "/" + child.name;
            if(child.name.equals(name)){
                results.add(childPath);
            }
            if(child instanceof Directory){
                search((Directory) child, childPath, name, results);
            }
        }
    }

    private FileSystemNode resolvePath(String path){
        FileSystemNode current = root;
        // traverse on the path one by one 
        for(String part : path.split("/")){
            if(part.isEmpty()) continue;
            if(!(current instanceof Directory)){
                throw new IllegalArgumentException("Invalid path: " + path);
            }
            current = ((Directory) current).getChild(part);
            if(current == null){
                throw new IllegalArgumentException("No such file or directory: " + path);
            }
        }
        return current;
    }


}


public class FIle_System_ {
    public static void main(String[] args) {
        FileSystem fs = new FileSystem();
        fs.mkdir("/home/user");
        fs.createFile("/home/user/notes.txt");
        fs.write("/home/user/notes.txt", "hello world");
        fs.createFile("/home/user/todo.txt");
        fs.mkdir("/home/backup");
        fs.createFile("/home/backup/notes.txt");

        System.out.println("ls /home/user: " + fs.ls("/home/user"));
        System.out.println("read notes.txt: " + fs.read("/home/user/notes.txt"));
        System.out.println("search notes.txt: " + fs.search("notes.txt"));
        System.out.println("size of /home: " + fs.root.getSize());

        try {
            fs.delete("/home/user", false);
        } catch (IllegalStateException e) {
            System.out.println("Error: " + e.getMessage());
        }
        fs.delete("/home/user", true);
        System.out.println("ls /home: " + fs.ls("/home"));
    }
}
