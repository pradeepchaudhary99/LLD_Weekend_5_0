"""
TOPIC: Abstract Factory pattern -- a factory of factories. Each
concrete factory (Linux/Windows) produces a whole FAMILY of related
objects (title, menu, background) that are guaranteed to belong to
the same theme, so the client can never accidentally mix a Linux
title with a Windows menu.
"""

from abc import ABC, abstractmethod


class Title(ABC):
    @abstractmethod
    def render_title(self) -> None: ...


class Menu(ABC):
    @abstractmethod
    def render_menu(self) -> None: ...


class Background(ABC):
    @abstractmethod
    def render_background(self) -> None: ...


class LinuxTitle(Title):
    def render_title(self) -> None:
        print("Linux Title")


class LinuxMenu(Menu):
    def render_menu(self) -> None:
        print("Linux Menu")


class LinuxBackground(Background):
    def render_background(self) -> None:
        print("Linux Background")


class WindowsTitle(Title):
    def render_title(self) -> None:
        print("Windows Title")


class WindowsMenu(Menu):
    def render_menu(self) -> None:
        print("Windows Menu")


class WindowsBackground(Background):
    def render_background(self) -> None:
        print("Windows background")


class ThemeFactory(ABC):
    @abstractmethod
    def get_title(self) -> Title: ...

    @abstractmethod
    def get_menu(self) -> Menu: ...

    @abstractmethod
    def get_background(self) -> Background: ...


class WindowsFactory(ThemeFactory):
    def get_title(self) -> Title:
        return WindowsTitle()

    def get_menu(self) -> Menu:
        return WindowsMenu()

    def get_background(self) -> Background:
        return WindowsBackground()


class LinuxFactory(ThemeFactory):
    def get_title(self) -> Title:
        return LinuxTitle()

    def get_menu(self) -> Menu:
        return LinuxMenu()

    def get_background(self) -> Background:
        return LinuxBackground()


class Application:
    def __init__(self) -> None:
        self.factory: ThemeFactory | None = None

    def set_factory(self, factory: ThemeFactory) -> None:
        self.factory = factory

    def render_ui(self) -> None:
        self.factory.get_background().render_background()
        self.factory.get_menu().render_menu()
        self.factory.get_title().render_title()


def main() -> None:
    application = Application()

    application.set_factory(LinuxFactory())
    application.render_ui()

    print()
    application.set_factory(WindowsFactory())
    application.render_ui()


if __name__ == "__main__":
    main()
