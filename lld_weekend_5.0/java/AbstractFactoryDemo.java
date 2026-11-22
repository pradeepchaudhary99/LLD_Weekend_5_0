

interface Title{
    void renderTitle();
}

interface Menu{
    void renderMenu();
}

interface Background{
    void renderBackground();
}


class Linux_Title implements Title{
    @Override
    public void renderTitle() {
        System.out.println("Linux Title");
    }    
}
class Linux_Menu implements Menu{
    @Override
    public void renderMenu() {
        System.out.println("Linux Menu");
    }    
}
class Linux_Background implements Background{
    @Override
    public void renderBackground() {
        System.out.println("Linux Background");
    }    
}


class Window_Title implements Title{
    @Override
    public void renderTitle() {
        System.out.println("Windows Title");
    }    
}
class Window_Menu implements Menu{
    @Override
    public void renderMenu() {
        System.out.println("Windows Menu");
    }    
}
class Window_Background implements Background{
    @Override
    public void renderBackground() {
        System.out.println("Windows background");
    }    
}


interface ThemeFactory{
    Title getTitle();
    Menu getMenu();
    Background getBackground();
}

class WindowsFactory implements ThemeFactory{

    @Override
    public Title getTitle() {
        return new Window_Title();
    }

    @Override
    public Menu getMenu() {
        return new Window_Menu();
    }

    @Override
    public Background getBackground() {
        return new Window_Background();
    }
    
}


class Linux_Theme implements ThemeFactory{
    @Override
    public Title getTitle() {
        return new Linux_Title();
    }

    @Override
    public Menu getMenu() {
        return new Linux_Menu();
    }

    @Override
    public Background getBackground() {
        return new Linux_Background();
    }
}

//LinuxTheme & WindowsTheme


class Application{
    ThemeFactory factory;
    void setFactory(ThemeFactory factory){
        this.factory = factory;
    }

    void renderUI(){
        factory.getBackground().renderBackground();
        factory.getMenu().renderMenu();
        factory.getTitle().renderTitle();
    }
}

public class AbstractFactoryDemo {
    public static void main(String[] args) {
        Application application = new Application();

        ThemeFactory factory = new Linux_Theme();
        application.setFactory(factory);

        // application.setFactory(new WindowsFactory());
        application.renderUI();
    }
}
