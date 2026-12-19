// =====================================================================
// TOPIC: In-memory file system (LLD interview question).
// Composite pattern: File and Directory are both FileSystemNode, so size
// and removal work uniformly. FileSystem resolves absolute paths segment
// by segment.
//
// C# note: Java's TreeMap maps to SortedDictionary (ordinal comparer so
// ls() order matches Java's String ordering).
// =====================================================================

using System;
using System.Collections.Generic;

namespace LldWeekend.FileSystemDemo
{
    public abstract class FileSystemNode
    {
        public string Name { get; set; }
        public Directory Parent { get; set; }
        public long CreatedAt { get; } = Now();
        public long ModifiedAt { get; protected set; }

        protected FileSystemNode(string name)
        {
            Name = name;
            ModifiedAt = CreatedAt;
        }

        protected static long Now() => DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();

        public void Rename(string newName)
        {
            if (Parent != null)
            {
                Parent.Children.Remove(Name);
                Parent.Children[newName] = this;
            }
            Name = newName;
            ModifiedAt = Now();
        }

        public void Remove()
        {
            if (Parent != null)
                Parent.RemoveChild(Name);
        }

        public abstract int GetSize();
    }

    public class File : FileSystemNode
    {
        public string Content { get; private set; } = "";

        public File(string name) : base(name) { }

        public string Read() => Content;

        public void Write(string content)
        {
            Content = content;
            ModifiedAt = Now();
        }

        public override int GetSize() => Content.Length;
    }

    public class Directory : FileSystemNode
    {
        public SortedDictionary<string, FileSystemNode> Children { get; } =
            new SortedDictionary<string, FileSystemNode>(StringComparer.Ordinal);

        public Directory(string name) : base(name) { }

        public void AddChild(FileSystemNode node)
        {
            node.Parent = this;
            Children[node.Name] = node;
            ModifiedAt = Now();
        }

        public void RemoveChild(string name)
        {
            Children.Remove(name);
            ModifiedAt = Now();
        }

        public FileSystemNode GetChild(string name) =>
            Children.TryGetValue(name, out var child) ? child : null;

        public override int GetSize()
        {
            int size = 0;
            foreach (var child in Children.Values)
                size += child.GetSize();
            return size;
        }
    }

    public class FileSystem
    {
        public Directory Root { get; } = new Directory("");

        public void Mkdir(string path)
        {
            Directory current = Root;
            foreach (var part in path.Split('/'))
            {
                if (part.Length == 0) continue;
                FileSystemNode child = current.GetChild(part);
                if (child == null)
                {
                    child = new Directory(part);
                    current.AddChild(child);
                }
                else if (child is not Directory)
                {
                    throw new ArgumentException(part + " is a file");
                }
                current = (Directory)child;
            }
        }

        public void CreateFile(string path)
        {
            int idx = path.LastIndexOf('/');
            var parent = (Directory)ResolvePath(path.Substring(0, idx));
            parent.AddChild(new File(path.Substring(idx + 1)));
        }

        public void Write(string path, string content) => ((File)ResolvePath(path)).Write(content);

        public string Read(string path) => ((File)ResolvePath(path)).Read();

        public List<string> Ls(string path)
        {
            var node = ResolvePath(path);
            var names = new List<string>();
            if (node is Directory dir)
                names.AddRange(dir.Children.Keys);
            else
                names.Add(node.Name);
            return names;
        }

        public void Delete(string path, bool recursive)
        {
            var node = ResolvePath(path);
            if (node == Root)
                throw new ArgumentException("Cannot delete root");
            if (node is Directory dir && dir.Children.Count > 0 && !recursive)
                throw new InvalidOperationException("Directory not empty: " + path);
            node.Remove();
        }

        public List<string> Search(string name)
        {
            var results = new List<string>();
            Search(Root, "", name, results);
            return results;
        }

        private void Search(Directory dir, string dirPath, string name, List<string> results)
        {
            foreach (var child in dir.Children.Values)
            {
                string childPath = dirPath + "/" + child.Name;
                if (child.Name == name)
                    results.Add(childPath);
                if (child is Directory sub)
                    Search(sub, childPath, name, results);
            }
        }

        private FileSystemNode ResolvePath(string path)
        {
            FileSystemNode current = Root;
            // traverse the path one segment at a time
            foreach (var part in path.Split('/'))
            {
                if (part.Length == 0) continue;
                if (current is not Directory dir)
                    throw new ArgumentException("Invalid path: " + path);
                current = dir.GetChild(part);
                if (current == null)
                    throw new ArgumentException("No such file or directory: " + path);
            }
            return current;
        }
    }

    public static class Program
    {
        // Java-style List.toString(): [a, b]
        private static string Fmt(List<string> items) => "[" + string.Join(", ", items) + "]";

        public static void Main()
        {
            var fs = new FileSystem();
            fs.Mkdir("/home/user");
            fs.CreateFile("/home/user/notes.txt");
            fs.Write("/home/user/notes.txt", "hello world");
            fs.CreateFile("/home/user/todo.txt");
            fs.Mkdir("/home/backup");
            fs.CreateFile("/home/backup/notes.txt");

            Console.WriteLine("ls /home/user: " + Fmt(fs.Ls("/home/user")));
            Console.WriteLine("read notes.txt: " + fs.Read("/home/user/notes.txt"));
            Console.WriteLine("search notes.txt: " + Fmt(fs.Search("notes.txt")));
            Console.WriteLine("size of /home: " + fs.Root.GetSize());

            try
            {
                fs.Delete("/home/user", false);
            }
            catch (InvalidOperationException e)
            {
                Console.WriteLine("Error: " + e.Message);
            }
            fs.Delete("/home/user", true);
            Console.WriteLine("ls /home: " + Fmt(fs.Ls("/home")));
        }
    }
}
