// =====================================================================
// TOPIC: Abstract Factory pattern -- a factory of factories. Each
// concrete factory (Linux/Windows) produces a whole FAMILY of related
// objects (title, menu, background) that are guaranteed to belong to
// the same theme, so the client can never accidentally mix a Linux
// title with a Windows menu.
// =====================================================================

using System;

namespace LldWeekend.AbstractFactoryDemo
{
    public interface ITitle
    {
        void RenderTitle();
    }

    public interface IMenu
    {
        void RenderMenu();
    }

    public interface IBackground
    {
        void RenderBackground();
    }

    public class LinuxTitle : ITitle
    {
        public void RenderTitle() => Console.WriteLine("Linux Title");
    }

    public class LinuxMenu : IMenu
    {
        public void RenderMenu() => Console.WriteLine("Linux Menu");
    }

    public class LinuxBackground : IBackground
    {
        public void RenderBackground() => Console.WriteLine("Linux Background");
    }

    public class WindowsTitle : ITitle
    {
        public void RenderTitle() => Console.WriteLine("Windows Title");
    }

    public class WindowsMenu : IMenu
    {
        public void RenderMenu() => Console.WriteLine("Windows Menu");
    }

    public class WindowsBackground : IBackground
    {
        public void RenderBackground() => Console.WriteLine("Windows background");
    }

    public interface IThemeFactory
    {
        ITitle GetTitle();
        IMenu GetMenu();
        IBackground GetBackground();
    }

    public class WindowsFactory : IThemeFactory
    {
        public ITitle GetTitle() => new WindowsTitle();
        public IMenu GetMenu() => new WindowsMenu();
        public IBackground GetBackground() => new WindowsBackground();
    }

    public class LinuxFactory : IThemeFactory
    {
        public ITitle GetTitle() => new LinuxTitle();
        public IMenu GetMenu() => new LinuxMenu();
        public IBackground GetBackground() => new LinuxBackground();
    }

    public class Application
    {
        private IThemeFactory _factory;

        public void SetFactory(IThemeFactory factory) => _factory = factory;

        public void RenderUI()
        {
            _factory.GetBackground().RenderBackground();
            _factory.GetMenu().RenderMenu();
            _factory.GetTitle().RenderTitle();
        }
    }

    public static class AbstractFactoryDemoProgram
    {
        public static void Main()
        {
            var application = new Application();

            application.SetFactory(new LinuxFactory());
            application.RenderUI();

            Console.WriteLine();
            application.SetFactory(new WindowsFactory());
            application.RenderUI();
        }
    }
}
