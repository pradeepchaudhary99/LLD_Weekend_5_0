// =====================================================================
// TOPIC: In-memory file system (LLD interview question).
// FileSystemNode is the common abstraction for File and Directory
// (Composite pattern). FileSystem offers mkdir, createFile, read/write,
// ls, delete (optionally recursive) and search by name over absolute
// paths. Directory children are kept sorted by name for stable output.
//
// Go note: no inheritance - File and Directory embed a shared nodeBase
// struct and satisfy the FileSystemNode interface. Java exceptions
// become returned errors; sorted children come from sorting map keys
// (Java used a TreeMap).
// =====================================================================

package main

import (
	"errors"
	"fmt"
	"sort"
	"strings"
	"sync"
	"time"
)

type FileSystemNode interface {
	Name() string
	Size() int
	base() *nodeBase
}

// nodeBase holds the fields shared by files and directories.
type nodeBase struct {
	name       string
	parent     *Directory
	createdAt  time.Time
	modifiedAt time.Time
}

func newBase(name string) nodeBase {
	now := time.Now()
	return nodeBase{name: name, createdAt: now, modifiedAt: now}
}

func (b *nodeBase) Name() string    { return b.name }
func (b *nodeBase) base() *nodeBase { return b }

type File struct {
	nodeBase
	content string
}

func NewFile(name string) *File { return &File{nodeBase: newBase(name)} }

func (f *File) Read() string { return f.content }

func (f *File) Write(content string) {
	f.content = content
	f.modifiedAt = time.Now()
}

func (f *File) Size() int { return len(f.content) }

type Directory struct {
	nodeBase
	children map[string]FileSystemNode
}

func NewDirectory(name string) *Directory {
	return &Directory{nodeBase: newBase(name), children: map[string]FileSystemNode{}}
}

func (d *Directory) AddChild(n FileSystemNode) {
	n.base().parent = d
	d.children[n.Name()] = n
	d.modifiedAt = time.Now()
}

func (d *Directory) RemoveChild(name string) {
	delete(d.children, name)
	d.modifiedAt = time.Now()
}

func (d *Directory) GetChild(name string) FileSystemNode { return d.children[name] }

// sortedNames returns child names in order (deterministic iteration).
func (d *Directory) sortedNames() []string {
	names := make([]string, 0, len(d.children))
	for k := range d.children {
		names = append(names, k)
	}
	sort.Strings(names)
	return names
}

func (d *Directory) Size() int {
	size := 0
	for _, c := range d.children {
		size += c.Size()
	}
	return size
}

func remove(n FileSystemNode) {
	if p := n.base().parent; p != nil {
		p.RemoveChild(n.Name())
	}
}

var (
	ErrNotEmpty = errors.New("Directory not empty")
)

type FileSystem struct {
	mu   sync.Mutex
	root *Directory
}

func NewFileSystem() *FileSystem { return &FileSystem{root: NewDirectory("")} }

// parts splits a path on "/" and drops empty segments.
func parts(path string) []string {
	var out []string
	for _, p := range strings.Split(path, "/") {
		if p != "" {
			out = append(out, p)
		}
	}
	return out
}

func (fs *FileSystem) Mkdir(path string) error {
	fs.mu.Lock()
	defer fs.mu.Unlock()
	current := fs.root
	for _, part := range parts(path) {
		child := current.GetChild(part)
		if child == nil {
			d := NewDirectory(part)
			current.AddChild(d)
			current = d
			continue
		}
		d, ok := child.(*Directory)
		if !ok {
			return fmt.Errorf("%s is a file", part)
		}
		current = d
	}
	return nil
}

func (fs *FileSystem) CreateFile(path string) error {
	fs.mu.Lock()
	defer fs.mu.Unlock()
	idx := strings.LastIndex(path, "/")
	node, err := fs.resolvePath(path[:idx])
	if err != nil {
		return err
	}
	parent, ok := node.(*Directory)
	if !ok {
		return fmt.Errorf("not a directory: %s", path[:idx])
	}
	parent.AddChild(NewFile(path[idx+1:]))
	return nil
}

func (fs *FileSystem) fileAt(path string) (*File, error) {
	node, err := fs.resolvePath(path)
	if err != nil {
		return nil, err
	}
	f, ok := node.(*File)
	if !ok {
		return nil, fmt.Errorf("not a file: %s", path)
	}
	return f, nil
}

func (fs *FileSystem) Write(path, content string) error {
	fs.mu.Lock()
	defer fs.mu.Unlock()
	f, err := fs.fileAt(path)
	if err != nil {
		return err
	}
	f.Write(content)
	return nil
}

func (fs *FileSystem) Read(path string) (string, error) {
	fs.mu.Lock()
	defer fs.mu.Unlock()
	f, err := fs.fileAt(path)
	if err != nil {
		return "", err
	}
	return f.Read(), nil
}

func (fs *FileSystem) Ls(path string) ([]string, error) {
	fs.mu.Lock()
	defer fs.mu.Unlock()
	node, err := fs.resolvePath(path)
	if err != nil {
		return nil, err
	}
	if d, ok := node.(*Directory); ok {
		return d.sortedNames(), nil
	}
	return []string{node.Name()}, nil
}

func (fs *FileSystem) Delete(path string, recursive bool) error {
	fs.mu.Lock()
	defer fs.mu.Unlock()
	node, err := fs.resolvePath(path)
	if err != nil {
		return err
	}
	if node == FileSystemNode(fs.root) {
		return errors.New("cannot delete root")
	}
	if d, ok := node.(*Directory); ok && len(d.children) > 0 && !recursive {
		return fmt.Errorf("%w: %s", ErrNotEmpty, path)
	}
	remove(node)
	return nil
}

func (fs *FileSystem) Search(name string) []string {
	fs.mu.Lock()
	defer fs.mu.Unlock()
	var results []string
	search(fs.root, "", name, &results)
	return results
}

func search(dir *Directory, dirPath, name string, results *[]string) {
	for _, key := range dir.sortedNames() {
		child := dir.children[key]
		childPath := dirPath + "/" + child.Name()
		if child.Name() == name {
			*results = append(*results, childPath)
		}
		if d, ok := child.(*Directory); ok {
			search(d, childPath, name, results)
		}
	}
}

func (fs *FileSystem) resolvePath(path string) (FileSystemNode, error) {
	var current FileSystemNode = fs.root
	for _, part := range parts(path) {
		d, ok := current.(*Directory)
		if !ok {
			return nil, fmt.Errorf("invalid path: %s", path)
		}
		current = d.GetChild(part)
		if current == nil {
			return nil, fmt.Errorf("no such file or directory: %s", path)
		}
	}
	return current, nil
}

// list formats a slice like Java's List.toString: [a, b].
func list(items []string) string { return "[" + strings.Join(items, ", ") + "]" }

func must(err error) {
	if err != nil {
		panic(err)
	}
}

func main() {
	fs := NewFileSystem()
	must(fs.Mkdir("/home/user"))
	must(fs.CreateFile("/home/user/notes.txt"))
	must(fs.Write("/home/user/notes.txt", "hello world"))
	must(fs.CreateFile("/home/user/todo.txt"))
	must(fs.Mkdir("/home/backup"))
	must(fs.CreateFile("/home/backup/notes.txt"))

	names, _ := fs.Ls("/home/user")
	fmt.Println("ls /home/user:", list(names))
	content, _ := fs.Read("/home/user/notes.txt")
	fmt.Println("read notes.txt:", content)
	fmt.Println("search notes.txt:", list(fs.Search("notes.txt")))
	fmt.Println("size of /home:", fs.root.Size())

	if err := fs.Delete("/home/user", false); errors.Is(err, ErrNotEmpty) {
		fmt.Println("Error:", err)
	} else {
		must(err)
	}
	must(fs.Delete("/home/user", true))
	names, _ = fs.Ls("/home")
	fmt.Println("ls /home:", list(names))
}
