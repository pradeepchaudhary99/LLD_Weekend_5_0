// =====================================================================
// TOPIC: Abstract Factory pattern -- a factory of factories. Each
// concrete factory (Linux/Windows) produces a whole FAMILY of related
// objects (title, menu, background) that are guaranteed to belong to
// the same theme, so the client can never accidentally mix a Linux
// title with a Windows menu.
// =====================================================================

#include <iostream>
#include <memory>

class Title {
public:
    virtual void renderTitle() = 0;
    virtual ~Title() = default;
};

class Menu {
public:
    virtual void renderMenu() = 0;
    virtual ~Menu() = default;
};

class Background {
public:
    virtual void renderBackground() = 0;
    virtual ~Background() = default;
};

class LinuxTitle : public Title {
public:
    void renderTitle() override { std::cout << "Linux Title\n"; }
};
class LinuxMenu : public Menu {
public:
    void renderMenu() override { std::cout << "Linux Menu\n"; }
};
class LinuxBackground : public Background {
public:
    void renderBackground() override { std::cout << "Linux Background\n"; }
};

class WindowsTitle : public Title {
public:
    void renderTitle() override { std::cout << "Windows Title\n"; }
};
class WindowsMenu : public Menu {
public:
    void renderMenu() override { std::cout << "Windows Menu\n"; }
};
class WindowsBackground : public Background {
public:
    void renderBackground() override { std::cout << "Windows background\n"; }
};

class ThemeFactory {
public:
    virtual std::unique_ptr<Title> getTitle() = 0;
    virtual std::unique_ptr<Menu> getMenu() = 0;
    virtual std::unique_ptr<Background> getBackground() = 0;
    virtual ~ThemeFactory() = default;
};

class WindowsFactory : public ThemeFactory {
public:
    std::unique_ptr<Title> getTitle() override { return std::make_unique<WindowsTitle>(); }
    std::unique_ptr<Menu> getMenu() override { return std::make_unique<WindowsMenu>(); }
    std::unique_ptr<Background> getBackground() override { return std::make_unique<WindowsBackground>(); }
};

class LinuxFactory : public ThemeFactory {
public:
    std::unique_ptr<Title> getTitle() override { return std::make_unique<LinuxTitle>(); }
    std::unique_ptr<Menu> getMenu() override { return std::make_unique<LinuxMenu>(); }
    std::unique_ptr<Background> getBackground() override { return std::make_unique<LinuxBackground>(); }
};

class Application {
public:
    void setFactory(std::unique_ptr<ThemeFactory> factory) { factory_ = std::move(factory); }

    void renderUI() {
        factory_->getBackground()->renderBackground();
        factory_->getMenu()->renderMenu();
        factory_->getTitle()->renderTitle();
    }

private:
    std::unique_ptr<ThemeFactory> factory_;
};

int main() {
    Application application;

    application.setFactory(std::make_unique<LinuxFactory>());
    application.renderUI();

    std::cout << "\n";
    application.setFactory(std::make_unique<WindowsFactory>());
    application.renderUI();

    return 0;
}
