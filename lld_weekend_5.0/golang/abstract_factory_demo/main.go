// =====================================================================
// TOPIC: Abstract Factory pattern -- a factory of factories. Each
// concrete factory (Linux/Windows) produces a whole FAMILY of related
// objects (title, menu, background) that are guaranteed to belong to
// the same theme, so the client can never accidentally mix a Linux
// title with a Windows menu.
// =====================================================================

package main

import "fmt"

type Title interface {
	RenderTitle()
}

type Menu interface {
	RenderMenu()
}

type Background interface {
	RenderBackground()
}

type LinuxTitle struct{}

func (LinuxTitle) RenderTitle() { fmt.Println("Linux Title") }

type LinuxMenu struct{}

func (LinuxMenu) RenderMenu() { fmt.Println("Linux Menu") }

type LinuxBackground struct{}

func (LinuxBackground) RenderBackground() { fmt.Println("Linux Background") }

type WindowsTitle struct{}

func (WindowsTitle) RenderTitle() { fmt.Println("Windows Title") }

type WindowsMenu struct{}

func (WindowsMenu) RenderMenu() { fmt.Println("Windows Menu") }

type WindowsBackground struct{}

func (WindowsBackground) RenderBackground() { fmt.Println("Windows background") }

type ThemeFactory interface {
	GetTitle() Title
	GetMenu() Menu
	GetBackground() Background
}

type WindowsFactory struct{}

func (WindowsFactory) GetTitle() Title           { return WindowsTitle{} }
func (WindowsFactory) GetMenu() Menu             { return WindowsMenu{} }
func (WindowsFactory) GetBackground() Background { return WindowsBackground{} }

type LinuxFactory struct{}

func (LinuxFactory) GetTitle() Title           { return LinuxTitle{} }
func (LinuxFactory) GetMenu() Menu             { return LinuxMenu{} }
func (LinuxFactory) GetBackground() Background { return LinuxBackground{} }

type Application struct {
	factory ThemeFactory
}

func (a *Application) SetFactory(factory ThemeFactory) {
	a.factory = factory
}

func (a *Application) RenderUI() {
	a.factory.GetBackground().RenderBackground()
	a.factory.GetMenu().RenderMenu()
	a.factory.GetTitle().RenderTitle()
}

func main() {
	application := &Application{}

	application.SetFactory(LinuxFactory{})
	application.RenderUI()

	fmt.Println()
	application.SetFactory(WindowsFactory{})
	application.RenderUI()
}
