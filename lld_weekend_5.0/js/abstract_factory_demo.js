// =====================================================================
// TOPIC: Abstract Factory pattern -- a factory of factories. Each
// concrete factory (Linux/Windows) produces a whole FAMILY of related
// objects (title, menu, background) that are guaranteed to belong to
// the same theme, so the client can never accidentally mix a Linux
// title with a Windows menu.
// =====================================================================

"use strict";

class LinuxTitle {
  renderTitle() {
    console.log("Linux Title");
  }
}
class LinuxMenu {
  renderMenu() {
    console.log("Linux Menu");
  }
}
class LinuxBackground {
  renderBackground() {
    console.log("Linux Background");
  }
}

class WindowsTitle {
  renderTitle() {
    console.log("Windows Title");
  }
}
class WindowsMenu {
  renderMenu() {
    console.log("Windows Menu");
  }
}
class WindowsBackground {
  renderBackground() {
    console.log("Windows background");
  }
}

class WindowsFactory {
  getTitle() {
    return new WindowsTitle();
  }
  getMenu() {
    return new WindowsMenu();
  }
  getBackground() {
    return new WindowsBackground();
  }
}

class LinuxFactory {
  getTitle() {
    return new LinuxTitle();
  }
  getMenu() {
    return new LinuxMenu();
  }
  getBackground() {
    return new LinuxBackground();
  }
}

class Application {
  setFactory(factory) {
    this.factory = factory;
  }

  renderUI() {
    this.factory.getBackground().renderBackground();
    this.factory.getMenu().renderMenu();
    this.factory.getTitle().renderTitle();
  }
}

function main() {
  const application = new Application();

  application.setFactory(new LinuxFactory());
  application.renderUI();

  console.log();
  application.setFactory(new WindowsFactory());
  application.renderUI();
}

main();
