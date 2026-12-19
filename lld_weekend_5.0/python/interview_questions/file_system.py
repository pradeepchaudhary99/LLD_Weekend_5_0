"""
TOPIC: In-memory file system (LLD interview question).
Composite pattern: File and Directory are both FileSystemNode, so size and
removal work uniformly. FileSystem resolves absolute paths segment by segment.

Python note: dicts keep insertion order, so ls() sorts names to match the
other languages.
"""

import time
from abc import ABC, abstractmethod
from typing import Dict, List, Optional


class FileSystemNode(ABC):
    def __init__(self, name: str) -> None:
        self.name = name
        self.parent: Optional["Directory"] = None
        self.created_at = time.time()
        self.modified_at = self.created_at

    def rename(self, new_name: str) -> None:
        if self.parent is not None:
            del self.parent.children[self.name]
            self.parent.children[new_name] = self
        self.name = new_name
        self.modified_at = time.time()

    def remove(self) -> None:
        if self.parent is not None:
            self.parent.remove_child(self.name)

    @abstractmethod
    def get_size(self) -> int: ...


class File(FileSystemNode):
    def __init__(self, name: str) -> None:
        super().__init__(name)
        self.content = ""

    def read(self) -> str:
        return self.content

    def write(self, content: str) -> None:
        self.content = content
        self.modified_at = time.time()

    def get_size(self) -> int:
        return len(self.content)


class Directory(FileSystemNode):
    def __init__(self, name: str) -> None:
        super().__init__(name)
        self.children: Dict[str, FileSystemNode] = {}

    def add_child(self, node: FileSystemNode) -> None:
        node.parent = self
        self.children[node.name] = node
        self.modified_at = time.time()

    def remove_child(self, name: str) -> None:
        self.children.pop(name, None)
        self.modified_at = time.time()

    def get_child(self, name: str) -> Optional[FileSystemNode]:
        return self.children.get(name)

    def get_size(self) -> int:
        return sum(child.get_size() for child in self.children.values())


class FileSystem:
    def __init__(self) -> None:
        self.root = Directory("")

    def mkdir(self, path: str) -> None:
        current = self.root
        for part in path.split("/"):
            if not part:
                continue
            child = current.get_child(part)
            if child is None:
                child = Directory(part)
                current.add_child(child)
            elif not isinstance(child, Directory):
                raise ValueError(f"{part} is a file")
            current = child

    def create_file(self, path: str) -> None:
        parent_path, _, name = path.rpartition("/")
        parent = self._resolve_path(parent_path)
        parent.add_child(File(name))

    def write(self, path: str, content: str) -> None:
        self._resolve_path(path).write(content)

    def read(self, path: str) -> str:
        return self._resolve_path(path).read()

    def ls(self, path: str) -> List[str]:
        node = self._resolve_path(path)
        if isinstance(node, Directory):
            return sorted(node.children.keys())
        return [node.name]

    def delete(self, path: str, recursive: bool) -> None:
        node = self._resolve_path(path)
        if node is self.root:
            raise ValueError("Cannot delete root")
        if isinstance(node, Directory) and node.children and not recursive:
            raise RuntimeError(f"Directory not empty: {path}")
        node.remove()

    def search(self, name: str) -> List[str]:
        results: List[str] = []
        self._search(self.root, "", name, results)
        return results

    def _search(self, directory: Directory, dir_path: str, name: str, results: List[str]) -> None:
        for key in sorted(directory.children):
            child = directory.children[key]
            child_path = f"{dir_path}/{child.name}"
            if child.name == name:
                results.append(child_path)
            if isinstance(child, Directory):
                self._search(child, child_path, name, results)

    def _resolve_path(self, path: str) -> FileSystemNode:
        current: FileSystemNode = self.root
        # traverse on the path one by one
        for part in path.split("/"):
            if not part:
                continue
            if not isinstance(current, Directory):
                raise ValueError(f"Invalid path: {path}")
            child = current.get_child(part)
            if child is None:
                raise ValueError(f"No such file or directory: {path}")
            current = child
        return current


def main() -> None:
    fs = FileSystem()
    fs.mkdir("/home/user")
    fs.create_file("/home/user/notes.txt")
    fs.write("/home/user/notes.txt", "hello world")
    fs.create_file("/home/user/todo.txt")
    fs.mkdir("/home/backup")
    fs.create_file("/home/backup/notes.txt")

    print(f"ls /home/user: {fs.ls('/home/user')}")
    print(f"read notes.txt: {fs.read('/home/user/notes.txt')}")
    print(f"search notes.txt: {fs.search('notes.txt')}")
    print(f"size of /home: {fs.root.get_size()}")

    try:
        fs.delete("/home/user", False)
    except RuntimeError as e:
        print(f"Error: {e}")
    fs.delete("/home/user", True)
    print(f"ls /home: {fs.ls('/home')}")


if __name__ == "__main__":
    main()
