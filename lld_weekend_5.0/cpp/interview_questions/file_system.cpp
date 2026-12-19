// =====================================================================
// TOPIC: In-memory file system (LLD interview question).
// Composite pattern: FileSystemNode is the common interface, File is a
// leaf and Directory a composite holding children. FileSystem offers
// mkdir, createFile, read/write, ls, delete (optionally recursive) and
// search over absolute paths.
//
// C++ note: a Directory OWNS its children via unique_ptr in a std::map
// (sorted by name like Java's TreeMap); parent is a non-owning raw
// pointer, so deleting a subtree is automatic (RAII). Java's instanceof
// / casts become dynamic_cast. Java exceptions map to std::invalid_argument
// and std::logic_error. split("/") is done with a small helper.
// =====================================================================

#include <chrono>
#include <iostream>
#include <map>
#include <memory>
#include <stdexcept>
#include <string>
#include <utility>
#include <vector>

static long long nowMillis() {
    using namespace std::chrono;
    return duration_cast<milliseconds>(system_clock::now().time_since_epoch()).count();
}

// Java-style list printing: [a, b]
static std::string listToString(const std::vector<std::string>& v) {
    std::string s = "[";
    for (size_t i = 0; i < v.size(); i++) {
        if (i) s += ", ";
        s += v[i];
    }
    return s + "]";
}

static std::vector<std::string> splitPath(const std::string& path) {
    std::vector<std::string> parts;
    std::string cur;
    for (char c : path) {
        if (c == '/') {
            if (!cur.empty()) parts.push_back(cur);
            cur.clear();
        } else {
            cur += c;
        }
    }
    if (!cur.empty()) parts.push_back(cur);
    return parts;  // empty segments are skipped, as in the Java code
}

class Directory;

class FileSystemNode {
public:
    std::string name;
    Directory* parent = nullptr;  // non-owning
    long long createdAt = nowMillis();
    long long modifiedAt = createdAt;

    explicit FileSystemNode(std::string n) : name(std::move(n)) {}
    virtual ~FileSystemNode() = default;

    void rename(const std::string& newName);
    void remove();  // detaches (and thereby destroys) this node; do not use it afterwards
    virtual int getSize() const = 0;
};

class File : public FileSystemNode {
public:
    std::string content;

    explicit File(std::string n) : FileSystemNode(std::move(n)) {}

    const std::string& read() const { return content; }
    void write(const std::string& c) {
        content = c;
        modifiedAt = nowMillis();
    }
    int getSize() const override { return static_cast<int>(content.size()); }
};

class Directory : public FileSystemNode {
public:
    std::map<std::string, std::unique_ptr<FileSystemNode>> children;

    explicit Directory(std::string n) : FileSystemNode(std::move(n)) {}

    FileSystemNode* addChild(std::unique_ptr<FileSystemNode> node) {
        node->parent = this;
        FileSystemNode* raw = node.get();
        children[node->name] = std::move(node);
        modifiedAt = nowMillis();
        return raw;
    }

    void removeChild(const std::string& childName) {
        children.erase(childName);
        modifiedAt = nowMillis();
    }

    FileSystemNode* getChild(const std::string& childName) const {
        auto it = children.find(childName);
        return it == children.end() ? nullptr : it->second.get();
    }

    int getSize() const override {
        int size = 0;
        for (const auto& kv : children) size += kv.second->getSize();
        return size;
    }
};

void FileSystemNode::rename(const std::string& newName) {
    if (parent != nullptr) {
        auto self = std::move(parent->children[name]);
        parent->children.erase(name);
        parent->children[newName] = std::move(self);
    }
    name = newName;
    modifiedAt = nowMillis();
}

void FileSystemNode::remove() {
    if (parent != nullptr) {
        std::string key = name;  // copy: the node is destroyed by removeChild
        parent->removeChild(key);
    }
}

class FileSystem {
    std::unique_ptr<Directory> root_ = std::make_unique<Directory>("");

    FileSystemNode* resolvePath(const std::string& path) {
        FileSystemNode* current = root_.get();
        for (const auto& part : splitPath(path)) {
            auto* dir = dynamic_cast<Directory*>(current);
            if (dir == nullptr) throw std::invalid_argument("Invalid path: " + path);
            current = dir->getChild(part);
            if (current == nullptr)
                throw std::invalid_argument("No such file or directory: " + path);
        }
        return current;
    }

    static File& asFile(FileSystemNode* node) {
        auto* f = dynamic_cast<File*>(node);
        if (f == nullptr) throw std::invalid_argument("Not a file");
        return *f;
    }

    static Directory& asDirectory(FileSystemNode* node) {
        auto* d = dynamic_cast<Directory*>(node);
        if (d == nullptr) throw std::invalid_argument("Not a directory");
        return *d;
    }

    void search(const Directory& dir, const std::string& dirPath, const std::string& name,
                std::vector<std::string>& results) const {
        for (const auto& kv : dir.children) {
            const FileSystemNode& child = *kv.second;
            std::string childPath = dirPath + "/" + child.name;
            if (child.name == name) results.push_back(childPath);
            if (auto* sub = dynamic_cast<const Directory*>(&child)) {
                search(*sub, childPath, name, results);
            }
        }
    }

public:
    Directory& root() { return *root_; }

    void mkdir(const std::string& path) {
        Directory* current = root_.get();
        for (const auto& part : splitPath(path)) {
            FileSystemNode* child = current->getChild(part);
            if (child == nullptr) {
                child = current->addChild(std::make_unique<Directory>(part));
            } else if (dynamic_cast<Directory*>(child) == nullptr) {
                throw std::invalid_argument(part + " is a file");
            }
            current = static_cast<Directory*>(child);
        }
    }

    void createFile(const std::string& path) {
        size_t idx = path.rfind('/');
        Directory& parent = asDirectory(resolvePath(path.substr(0, idx)));
        parent.addChild(std::make_unique<File>(path.substr(idx + 1)));
    }

    void write(const std::string& path, const std::string& content) {
        asFile(resolvePath(path)).write(content);
    }

    std::string read(const std::string& path) { return asFile(resolvePath(path)).read(); }

    std::vector<std::string> ls(const std::string& path) {
        FileSystemNode* node = resolvePath(path);
        std::vector<std::string> names;
        if (auto* dir = dynamic_cast<Directory*>(node)) {
            for (const auto& kv : dir->children) names.push_back(kv.first);
        } else {
            names.push_back(node->name);
        }
        return names;
    }

    void remove(const std::string& path, bool recursive) {
        FileSystemNode* node = resolvePath(path);
        if (node == root_.get()) throw std::invalid_argument("Cannot delete root");
        auto* dir = dynamic_cast<Directory*>(node);
        if (dir != nullptr && !dir->children.empty() && !recursive) {
            throw std::logic_error("Directory not empty: " + path);
        }
        node->remove();
    }

    std::vector<std::string> search(const std::string& name) const {
        std::vector<std::string> results;
        search(*root_, "", name, results);
        return results;
    }
};

int main() {
    FileSystem fs;
    fs.mkdir("/home/user");
    fs.createFile("/home/user/notes.txt");
    fs.write("/home/user/notes.txt", "hello world");
    fs.createFile("/home/user/todo.txt");
    fs.mkdir("/home/backup");
    fs.createFile("/home/backup/notes.txt");

    std::cout << "ls /home/user: " << listToString(fs.ls("/home/user")) << "\n";
    std::cout << "read notes.txt: " << fs.read("/home/user/notes.txt") << "\n";
    std::cout << "search notes.txt: " << listToString(fs.search("notes.txt")) << "\n";
    std::cout << "size of /home: " << fs.root().getSize() << "\n";

    try {
        fs.remove("/home/user", false);
    } catch (const std::logic_error& e) {
        std::cout << "Error: " << e.what() << "\n";
    }
    fs.remove("/home/user", true);
    std::cout << "ls /home: " << listToString(fs.ls("/home")) << "\n";
    return 0;
}
