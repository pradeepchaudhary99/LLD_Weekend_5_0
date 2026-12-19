// =====================================================================
// TOPIC: In-memory file system (LLD interview question).
// Composite pattern: File (leaf) and Directory (composite) share the
// FileSystemNode base, so size, removal and renaming work uniformly.
// FileSystem is the facade: mkdir, createFile, read/write, ls, delete
// and search, all addressed by absolute path.
//
// JS note: Java's TreeMap (sorted by name) becomes a Map whose keys are
// sorted on read; the default sort() compares UTF-16 units, like
// String.compareTo. JS has no abstract keyword, so the base class
// throws if instantiated directly. Lists print like Java: [a, b].
// =====================================================================

"use strict";

class FileSystemNode {
  constructor(name) {
    if (new.target === FileSystemNode) {
      throw new TypeError("FileSystemNode is abstract");
    }
    this.name = name;
    this.parent = null;
    this.createdAt = Date.now();
    this.modifiedAt = this.createdAt;
  }

  rename(newName) {
    if (this.parent !== null) {
      this.parent.children.delete(this.name);
      this.parent.children.set(newName, this);
    }
    this.name = newName;
    this.modifiedAt = Date.now();
  }

  remove() {
    if (this.parent !== null) this.parent.removeChild(this.name);
  }

  getSize() {
    throw new Error("getSize() must be implemented by subclass");
  }
}

class File extends FileSystemNode {
  content = "";

  read() {
    return this.content;
  }

  write(content) {
    this.content = content;
    this.modifiedAt = Date.now();
  }

  getSize() {
    return this.content.length;
  }
}

class Directory extends FileSystemNode {
  children = new Map();

  addChild(node) {
    node.parent = this;
    this.children.set(node.name, node);
    this.modifiedAt = Date.now();
  }

  removeChild(name) {
    this.children.delete(name);
    this.modifiedAt = Date.now();
  }

  getChild(name) {
    return this.children.get(name) ?? null;
  }

  // Children in name order (what Java's TreeMap gave for free).
  sortedChildren() {
    return [...this.children.keys()].sort().map((k) => this.children.get(k));
  }

  getSize() {
    let size = 0;
    for (const child of this.children.values()) size += child.getSize();
    return size;
  }
}

const formatList = (list) => `[${list.join(", ")}]`;

class FileSystem {
  root = new Directory("");

  mkdir(path) {
    let current = this.root;
    for (const part of path.split("/")) {
      if (part === "") continue;
      let child = current.getChild(part);
      if (child === null) {
        child = new Directory(part);
        current.addChild(child);
      } else if (!(child instanceof Directory)) {
        throw new Error(`${part} is a file`);
      }
      current = child;
    }
  }

  createFile(path) {
    const idx = path.lastIndexOf("/");
    const parent = this.#resolvePath(path.substring(0, idx));
    parent.addChild(new File(path.substring(idx + 1)));
  }

  write(path, content) {
    this.#resolvePath(path).write(content);
  }

  read(path) {
    return this.#resolvePath(path).read();
  }

  ls(path) {
    const node = this.#resolvePath(path);
    if (node instanceof Directory) return node.sortedChildren().map((c) => c.name);
    return [node.name];
  }

  delete(path, recursive) {
    const node = this.#resolvePath(path);
    if (node === this.root) throw new Error("Cannot delete root");
    if (node instanceof Directory && node.children.size > 0 && !recursive) {
      throw new Error(`Directory not empty: ${path}`);
    }
    node.remove();
  }

  search(name) {
    const results = [];
    this.#search(this.root, "", name, results);
    return results;
  }

  #search(dir, dirPath, name, results) {
    for (const child of dir.sortedChildren()) {
      const childPath = `${dirPath}/${child.name}`;
      if (child.name === name) results.push(childPath);
      if (child instanceof Directory) this.#search(child, childPath, name, results);
    }
  }

  #resolvePath(path) {
    let current = this.root;
    for (const part of path.split("/")) {
      if (part === "") continue;
      if (!(current instanceof Directory)) throw new Error(`Invalid path: ${path}`);
      current = current.getChild(part);
      if (current === null) throw new Error(`No such file or directory: ${path}`);
    }
    return current;
  }
}

const fs = new FileSystem();
fs.mkdir("/home/user");
fs.createFile("/home/user/notes.txt");
fs.write("/home/user/notes.txt", "hello world");
fs.createFile("/home/user/todo.txt");
fs.mkdir("/home/backup");
fs.createFile("/home/backup/notes.txt");

console.log(`ls /home/user: ${formatList(fs.ls("/home/user"))}`);
console.log(`read notes.txt: ${fs.read("/home/user/notes.txt")}`);
console.log(`search notes.txt: ${formatList(fs.search("notes.txt"))}`);
console.log(`size of /home: ${fs.root.getSize()}`);

try {
  fs.delete("/home/user", false);
} catch (e) {
  console.log(`Error: ${e.message}`);
}
fs.delete("/home/user", true);
console.log(`ls /home: ${formatList(fs.ls("/home"))}`);
