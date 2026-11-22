// 1. Product Interface
interface Notification {
    void send(String message);
}

// 2. Concrete Products
class EmailNotification implements Notification {
    public void send(String message) {
        System.out.println("Email: " + message);
    }
}

class SMSNotification implements Notification {
    public void send(String message) {
        System.out.println("SMS: " + message);
    }
}

class WhatsappNotification implements Notification{
    public void send(String message){
        System.out.println("Whatsapp: " + message);
    }
}



interface NotificationFactory{
    Notification getNotification();
}

class EmailNotificationFactory implements NotificationFactory{
    @Override
    public Notification getNotification() {
        return new EmailNotification();
    }
}


class SMSNotificationFactory implements NotificationFactory{
    @Override
    public Notification getNotification() {
        return new SMSNotification();
    }
}

class WhatsappNotificationFactory implements NotificationFactory{
    @Override
    public Notification getNotification() {
        return new WhatsappNotification();
    }
}




class NotificationService{
    NotificationFactory factory;

    void setFactory(NotificationFactory factory){
        this.factory = factory;
    }
    void sendNotification(String message){
        Notification notification = factory.getNotification();
        notification.send(message);
    }
}
















// 3. Abstract Creator
abstract class NotificationCreator {

    // Factory Method
    public abstract Notification createNotification();

    // Business Logic
    public void notifyUser(String message) {
        Notification notification = createNotification();
        notification.send(message);
    }
}

// 4. Concrete Creators
class EmailNotificationCreator extends NotificationCreator {
    @Override
    public Notification createNotification() {
        return new EmailNotification();
    }
}

class SMSNotificationCreator extends NotificationCreator {
    @Override
    public Notification createNotification() {
        return new SMSNotification();
    }
}


// 5. Client
public class FactoryMethodDemo {
    public static void main(String[] args) {

        NotificationService service = new NotificationService();

        service.setFactory(new EmailNotificationFactory());
        service.sendNotification("Hello Pradeep!");

        service.setFactory(new SMSNotificationFactory());
        service.sendNotification("Your OTP is 1234");

        service.setFactory(new WhatsappNotificationFactory());
        service.sendNotification("You have a new message");

        // Factory Method (subclass-driven) variant, same products:
        NotificationCreator creator = new EmailNotificationCreator();
        creator.notifyUser("Hello Pradeep!");

        creator = new SMSNotificationCreator();
        creator.notifyUser("Your OTP is 1234");
    }
}